package com.prep.interview.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.prep.interview.config.AiProviderConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.document.MetadataMode;
import org.springframework.ai.embedding.AbstractEmbeddingModel;
import org.springframework.ai.embedding.BatchingStrategy;
import org.springframework.ai.embedding.Embedding;
import org.springframework.ai.embedding.EmbeddingOptions;
import org.springframework.ai.embedding.EmbeddingRequest;
import org.springframework.ai.embedding.EmbeddingResponse;
import org.springframework.ai.embedding.EmbeddingResponseMetadata;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Spring AI 1.0.0-M6 EmbeddingModel backed by Google Gemini's embedding API
 * (gemini-embedding-001 with outputDimensionality=1024 and L2 normalization).
 * Activated when app.ai.embedding-provider=GEMINI (production on Render).
 */
@Component
@Primary
@ConditionalOnProperty(name = "app.ai.embedding-provider", havingValue = "GEMINI")
public class GeminiEmbeddingModel extends AbstractEmbeddingModel {

    private static final Logger log = LoggerFactory.getLogger(GeminiEmbeddingModel.class);

    public static final String TASK_RETRIEVAL_DOCUMENT = "RETRIEVAL_DOCUMENT";
    public static final String TASK_RETRIEVAL_QUERY = "RETRIEVAL_QUERY";
    private static final int MAX_BATCH_SIZE = 100;

    private final AiProviderConfig config;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final HttpClient httpClient;

    @Autowired
    public GeminiEmbeddingModel(AiProviderConfig config) {
        this(config, HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofSeconds(15))
                .build());
    }

    GeminiEmbeddingModel(AiProviderConfig config, HttpClient httpClient) {
        this.config = config;
        this.httpClient = httpClient;
        int dims = resolveDimensions();
        this.embeddingDimensions.set(dims);
        log.info("GeminiEmbeddingModel initialized (model={}, dimensions={})",
                resolveModel(), dims);
    }

    @Override
    public int dimensions() {
        return resolveDimensions();
    }

    @Override
    public EmbeddingResponse call(EmbeddingRequest request) {
        if (request == null || request.getInstructions() == null || request.getInstructions().isEmpty()) {
            throw new IllegalArgumentException("EmbeddingRequest instructions must not be null or empty");
        }
        List<float[]> vectors = embedTexts(request.getInstructions(), TASK_RETRIEVAL_QUERY);
        return toEmbeddingResponse(vectors);
    }

    @Override
    public float[] embed(String text) {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("Query text to embed must not be null or blank");
        }
        return embedTexts(List.of(text), TASK_RETRIEVAL_QUERY).get(0);
    }

    @Override
    public float[] embed(Document document) {
        if (document == null) {
            throw new IllegalArgumentException("Document to embed must not be null");
        }
        String text = extractDocumentText(document);
        return embedTexts(List.of(text), TASK_RETRIEVAL_DOCUMENT).get(0);
    }

    @Override
    public List<float[]> embed(List<Document> documents, EmbeddingOptions options, BatchingStrategy batchingStrategy) {
        if (documents == null || documents.isEmpty()) {
            throw new IllegalArgumentException("Documents list to embed must not be null or empty");
        }

        List<List<Document>> batches = batchingStrategy != null
                ? batchingStrategy.batch(documents)
                : List.of(documents);

        List<float[]> allVectors = new ArrayList<>(documents.size());
        for (List<Document> batch : batches) {
            List<String> texts = new ArrayList<>(batch.size());
            for (Document doc : batch) {
                texts.add(extractDocumentText(doc));
            }
            allVectors.addAll(embedTexts(texts, TASK_RETRIEVAL_DOCUMENT));
        }

        if (allVectors.size() != documents.size()) {
            throw new IllegalStateException("Embedding count mismatch: expected " + documents.size() + " got " + allVectors.size());
        }
        return allVectors;
    }

    private String extractDocumentText(Document document) {
        String text = document.getText();
        if (text == null || text.isBlank()) {
            text = document.getFormattedContent(MetadataMode.NONE);
        }
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("Document content to embed must not be blank");
        }
        return text;
    }

    private List<float[]> embedTexts(List<String> texts, String taskType) {
        List<float[]> results = new ArrayList<>(texts.size());
        for (int start = 0; start < texts.size(); start += MAX_BATCH_SIZE) {
            int end = Math.min(start + MAX_BATCH_SIZE, texts.size());
            List<String> slice = texts.subList(start, end);
            if (slice.size() == 1) {
                results.add(callSingleEmbed(slice.get(0), taskType));
            } else {
                results.addAll(callBatchEmbed(slice, taskType));
            }
        }
        return results;
    }

    private float[] callSingleEmbed(String text, String taskType) {
        String apiKey = requireApiKey();
        String model = resolveModel();
        String baseUrl = resolveBaseUrl();
        int dims = resolveDimensions();

        String uri = String.format("%s/v1beta/models/%s:embedContent?key=%s", baseUrl, model, apiKey);
        Map<String, Object> body = buildEmbedRequestPayload(model, text, taskType, dims);

        try {
            String json = objectMapper.writeValueAsString(body);
            HttpRequest httpRequest = HttpRequest.newBuilder()
                    .uri(URI.create(uri))
                    .header("Content-Type", "application/json")
                    .timeout(Duration.ofSeconds(resolveTimeoutSeconds()))
                    .POST(HttpRequest.BodyPublishers.ofString(json))
                    .build();

            HttpResponse<String> response = httpClient.send(httpRequest, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                log.error("Gemini single embedding failed (model={}, taskType={}, status={}): {}",
                        model, taskType, response.statusCode(), sanitizeErrorBody(response.body()));
                throw new RuntimeException("Gemini embedContent returned HTTP " + response.statusCode());
            }

            JsonNode root = objectMapper.readTree(response.body());
            JsonNode valuesNode = root.path("embedding").path("values");
            return parseAndNormalizeVector(valuesNode, dims, model, taskType);
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            log.error("Gemini single embedding request error (model={}, taskType={}): {}", model, taskType, e.getMessage(), e);
            throw new RuntimeException("Gemini single embedding failed: " + e.getMessage(), e);
        }
    }

    private List<float[]> callBatchEmbed(List<String> texts, String taskType) {
        String apiKey = requireApiKey();
        String model = resolveModel();
        String baseUrl = resolveBaseUrl();
        int dims = resolveDimensions();

        String uri = String.format("%s/v1beta/models/%s:batchEmbedContents?key=%s", baseUrl, model, apiKey);
        List<Map<String, Object>> requests = new ArrayList<>(texts.size());
        for (String text : texts) {
            requests.add(buildEmbedRequestPayload(model, text, taskType, dims));
        }

        try {
            String json = objectMapper.writeValueAsString(Map.of("requests", requests));
            HttpRequest httpRequest = HttpRequest.newBuilder()
                    .uri(URI.create(uri))
                    .header("Content-Type", "application/json")
                    .timeout(Duration.ofSeconds(resolveTimeoutSeconds()))
                    .POST(HttpRequest.BodyPublishers.ofString(json))
                    .build();

            HttpResponse<String> response = httpClient.send(httpRequest, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                log.error("Gemini batch embedding failed (model={}, taskType={}, batchSize={}, status={}): {}",
                        model, taskType, texts.size(), response.statusCode(), sanitizeErrorBody(response.body()));
                throw new RuntimeException("Gemini batchEmbedContents returned HTTP " + response.statusCode());
            }

            JsonNode root = objectMapper.readTree(response.body());
            JsonNode embeddingsNode = root.path("embeddings");
            if (!embeddingsNode.isArray() || embeddingsNode.size() != texts.size()) {
                log.error("Gemini batchEmbedContents count mismatch (expected={}, actual={})",
                        texts.size(), embeddingsNode.size());
                throw new IllegalStateException("Gemini batchEmbedContents returned unexpected embedding count: " + embeddingsNode.size());
            }

            List<float[]> vectors = new ArrayList<>(texts.size());
            for (JsonNode embNode : embeddingsNode) {
                vectors.add(parseAndNormalizeVector(embNode.path("values"), dims, model, taskType));
            }
            return vectors;
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            log.error("Gemini batch embedding request error (model={}, taskType={}, batchSize={}): {}",
                    model, taskType, texts.size(), e.getMessage(), e);
            throw new RuntimeException("Gemini batch embedding failed: " + e.getMessage(), e);
        }
    }

    private Map<String, Object> buildEmbedRequestPayload(String model, String text, String taskType, int dims) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("model", "models/" + model);
        payload.put("content", Map.of("parts", List.of(Map.of("text", text))));
        payload.put("taskType", taskType);
        payload.put("outputDimensionality", dims);
        return payload;
    }

    private float[] parseAndNormalizeVector(JsonNode valuesNode, int expectedDims, String model, String taskType) {
        if (!valuesNode.isArray() || valuesNode.size() != expectedDims) {
            int actual = valuesNode.isArray() ? valuesNode.size() : -1;
            log.error("Gemini embedding dimension mismatch (model={}, taskType={}, expected={}, actual={})",
                    model, taskType, expectedDims, actual);
            throw new IllegalStateException("Expected " + expectedDims + " embedding dimensions from Gemini, got " + actual);
        }

        float[] raw = new float[expectedDims];
        for (int i = 0; i < expectedDims; i++) {
            raw[i] = (float) valuesNode.get(i).asDouble();
        }
        return l2Normalize(raw);
    }

    /**
     * L2-normalizes a vector so its Euclidean norm equals 1.0 (required for truncated MRL
     * vectors from gemini-embedding-001 when using cosine similarity/distance).
     */
    public static float[] l2Normalize(float[] vector) {
        if (vector == null || vector.length == 0) {
            throw new IllegalArgumentException("Embedding vector must not be null or empty");
        }
        double sumSquares = 0.0;
        for (float v : vector) {
            sumSquares += (double) v * (double) v;
        }
        double norm = Math.sqrt(sumSquares);
        if (norm <= 1e-12 || Double.isNaN(norm) || Double.isInfinite(norm)) {
            throw new IllegalStateException("Cannot L2-normalize zero or non-finite embedding vector");
        }
        float[] normalized = new float[vector.length];
        for (int i = 0; i < vector.length; i++) {
            normalized[i] = (float) (vector[i] / norm);
        }
        return normalized;
    }

    private EmbeddingResponse toEmbeddingResponse(List<float[]> vectors) {
        List<Embedding> embeddings = new ArrayList<>(vectors.size());
        for (int i = 0; i < vectors.size(); i++) {
            embeddings.add(new Embedding(vectors.get(i), i));
        }
        EmbeddingResponseMetadata metadata = new EmbeddingResponseMetadata();
        metadata.setModel(resolveModel());
        return new EmbeddingResponse(embeddings, metadata);
    }

    private String requireApiKey() {
        String apiKey = config != null && config.getGemini() != null ? config.getGemini().getApiKey() : null;
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException("GEMINI_API_KEY is not configured for Gemini embeddings");
        }
        return apiKey.trim();
    }

    private String resolveModel() {
        String model = config != null && config.getGemini() != null ? config.getGemini().getEmbeddingModel() : null;
        return (model != null && !model.isBlank()) ? model.trim() : "gemini-embedding-001";
    }

    private int resolveDimensions() {
        int dims = config != null && config.getGemini() != null ? config.getGemini().getEmbeddingDimensions() : 1024;
        return dims > 0 ? dims : 1024;
    }

    private String resolveBaseUrl() {
        String baseUrl = config != null && config.getGemini() != null ? config.getGemini().getBaseUrl() : null;
        return (baseUrl != null && !baseUrl.isBlank()) ? baseUrl.replaceAll("/+$", "") : "https://generativelanguage.googleapis.com";
    }

    private int resolveTimeoutSeconds() {
        int timeout = config != null && config.getGemini() != null ? config.getGemini().getTimeoutSeconds() : 20;
        return timeout > 0 ? timeout : 20;
    }

    private String sanitizeErrorBody(String body) {
        if (body == null) return "";
        return body.length() > 400 ? body.substring(0, 400) + "..." : body;
    }
}
