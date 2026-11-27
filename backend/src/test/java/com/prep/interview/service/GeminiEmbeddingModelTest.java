package com.prep.interview.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.prep.interview.config.AiProviderConfig;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.EmbeddingOptionsBuilder;
import org.springframework.ai.embedding.EmbeddingRequest;
import org.springframework.ai.embedding.EmbeddingResponse;
import org.springframework.ai.embedding.TokenCountBatchingStrategy;

import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Flow;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class GeminiEmbeddingModelTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    private AiProviderConfig createConfig(String apiKey) {
        AiProviderConfig config = new AiProviderConfig();
        config.setProvider("GEMINI");
        config.setEmbeddingProvider("GEMINI");
        config.getGemini().setApiKey(apiKey);
        config.getGemini().setEmbeddingModel("gemini-embedding-001");
        config.getGemini().setEmbeddingDimensions(1024);
        config.getGemini().setBaseUrl("https://generativelanguage.googleapis.com");
        config.getGemini().setTimeoutSeconds(20);
        return config;
    }

    @Test
    void dimensionsReturnsConfigured1024() throws Exception {
        HttpClient httpClient = mock(HttpClient.class);
        GeminiEmbeddingModel model = new GeminiEmbeddingModel(createConfig("test-key"), httpClient);
        assertEquals(1024, model.dimensions());
    }

    @Test
    @SuppressWarnings("unchecked")
    void embedQueryUsesRetrievalQueryAndAppliesL2Normalization() throws Exception {
        HttpClient httpClient = mock(HttpClient.class);
        HttpResponse<String> response = mock(HttpResponse.class);
        when(response.statusCode()).thenReturn(200);
        when(response.body()).thenReturn(buildSingleResponseJson(1024, 3.0));
        when(httpClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class))).thenReturn(response);

        GeminiEmbeddingModel model = new GeminiEmbeddingModel(createConfig("test-key"), httpClient);
        float[] vector = model.embed("Spring Boot microservices architecture");

        assertEquals(1024, vector.length);
        assertEquals(1.0, euclideanNorm(vector), 1e-4);

        ArgumentCaptor<HttpRequest> reqCaptor = ArgumentCaptor.forClass(HttpRequest.class);
        verify(httpClient).send(reqCaptor.capture(), any());
        HttpRequest sent = reqCaptor.getValue();
        assertTrue(sent.uri().toString().contains(":embedContent"));

        JsonNode body = objectMapper.readTree(readBody(sent));
        assertEquals("models/gemini-embedding-001", body.get("model").asText());
        assertEquals("RETRIEVAL_QUERY", body.get("taskType").asText());
        assertEquals(1024, body.get("outputDimensionality").asInt());
        assertEquals("Spring Boot microservices architecture",
                body.path("content").path("parts").get(0).path("text").asText());
    }

    @Test
    @SuppressWarnings("unchecked")
    void embedDocumentUsesRetrievalDocumentAndL2Normalizes() throws Exception {
        HttpClient httpClient = mock(HttpClient.class);
        HttpResponse<String> response = mock(HttpResponse.class);
        when(response.statusCode()).thenReturn(200);
        when(response.body()).thenReturn(buildSingleResponseJson(1024, 5.0));
        when(httpClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class))).thenReturn(response);

        GeminiEmbeddingModel model = new GeminiEmbeddingModel(createConfig("test-key"), httpClient);
        float[] vector = model.embed(new Document("Built scalable Java APIs", Map.of("section", "EXPERIENCE")));

        assertEquals(1024, vector.length);
        assertEquals(1.0, euclideanNorm(vector), 1e-4);

        ArgumentCaptor<HttpRequest> reqCaptor = ArgumentCaptor.forClass(HttpRequest.class);
        verify(httpClient).send(reqCaptor.capture(), any());
        JsonNode body = objectMapper.readTree(readBody(reqCaptor.getValue()));
        assertEquals("RETRIEVAL_DOCUMENT", body.get("taskType").asText());
        assertEquals(1024, body.get("outputDimensionality").asInt());
    }

    @Test
    @SuppressWarnings("unchecked")
    void batchEmbedDocumentsUsesBatchEndpointAndRetrievalDocument() throws Exception {
        HttpClient httpClient = mock(HttpClient.class);
        HttpResponse<String> response = mock(HttpResponse.class);
        when(response.statusCode()).thenReturn(200);
        when(response.body()).thenReturn(buildBatchResponseJson(2, 1024));
        when(httpClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class))).thenReturn(response);

        GeminiEmbeddingModel model = new GeminiEmbeddingModel(createConfig("test-key"), httpClient);
        List<Document> docs = List.of(
                new Document("Chunk one experience"),
                new Document("Chunk two skills")
        );
        List<float[]> vectors = model.embed(docs, EmbeddingOptionsBuilder.builder().build(), new TokenCountBatchingStrategy());

        assertEquals(2, vectors.size());
        assertEquals(1024, vectors.get(0).length);
        assertEquals(1024, vectors.get(1).length);
        assertEquals(1.0, euclideanNorm(vectors.get(0)), 1e-4);
        assertEquals(1.0, euclideanNorm(vectors.get(1)), 1e-4);

        ArgumentCaptor<HttpRequest> reqCaptor = ArgumentCaptor.forClass(HttpRequest.class);
        verify(httpClient).send(reqCaptor.capture(), any());
        HttpRequest sent = reqCaptor.getValue();
        assertTrue(sent.uri().toString().contains(":batchEmbedContents"));

        JsonNode requestsNode = objectMapper.readTree(readBody(sent)).get("requests");
        assertEquals(2, requestsNode.size());
        assertEquals("RETRIEVAL_DOCUMENT", requestsNode.get(0).get("taskType").asText());
        assertEquals("RETRIEVAL_DOCUMENT", requestsNode.get(1).get("taskType").asText());
        assertEquals(1024, requestsNode.get(0).get("outputDimensionality").asInt());
    }

    @Test
    @SuppressWarnings("unchecked")
    void callEmbeddingRequestReturnsExpectedMetadataAndVectors() throws Exception {
        HttpClient httpClient = mock(HttpClient.class);
        HttpResponse<String> response = mock(HttpResponse.class);
        when(response.statusCode()).thenReturn(200);
        when(response.body()).thenReturn(buildSingleResponseJson(1024, 2.0));
        when(httpClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class))).thenReturn(response);

        GeminiEmbeddingModel model = new GeminiEmbeddingModel(createConfig("test-key"), httpClient);
        EmbeddingResponse embResponse = model.call(new EmbeddingRequest(
                List.of("backend system design query"),
                EmbeddingOptionsBuilder.builder().build()));

        assertEquals(1, embResponse.getResults().size());
        assertEquals(1024, embResponse.getResults().get(0).getOutput().length);
        assertEquals("gemini-embedding-001", embResponse.getMetadata().getModel());
    }

    @Test
    void throwsExplicitlyWhenApiKeyMissing() {
        HttpClient httpClient = mock(HttpClient.class);
        GeminiEmbeddingModel model = new GeminiEmbeddingModel(createConfig("  "), httpClient);
        IllegalStateException ex = assertThrows(IllegalStateException.class, () -> model.embed("query"));
        assertTrue(ex.getMessage().contains("GEMINI_API_KEY"));
    }

    @Test
    @SuppressWarnings("unchecked")
    void throwsExplicitlyOnNon200OrDimensionMismatch() throws Exception {
        HttpClient httpClient = mock(HttpClient.class);
        HttpResponse<String> errorResp = mock(HttpResponse.class);
        when(errorResp.statusCode()).thenReturn(403);
        when(errorResp.body()).thenReturn("{\"error\":{\"message\":\"API key invalid\"}}");
        when(httpClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class))).thenReturn(errorResp);

        GeminiEmbeddingModel model = new GeminiEmbeddingModel(createConfig("bad-key"), httpClient);
        RuntimeException httpEx = assertThrows(RuntimeException.class, () -> model.embed("query"));
        assertTrue(httpEx.getMessage().contains("403"));

        HttpResponse<String> wrongDimsResp = mock(HttpResponse.class);
        when(wrongDimsResp.statusCode()).thenReturn(200);
        when(wrongDimsResp.body()).thenReturn(buildSingleResponseJson(768, 1.0));
        when(httpClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class))).thenReturn(wrongDimsResp);

        IllegalStateException dimEx = assertThrows(IllegalStateException.class, () -> model.embed("query"));
        assertTrue(dimEx.getMessage().contains("1024"));
    }

    private String buildSingleResponseJson(int dims, double scale) throws Exception {
        List<Double> values = new ArrayList<>(dims);
        for (int i = 0; i < dims; i++) {
            values.add((i + 1) * scale * 0.01);
        }
        return objectMapper.writeValueAsString(Map.of("embedding", Map.of("values", values)));
    }

    private String buildBatchResponseJson(int count, int dims) throws Exception {
        List<Map<String, Object>> embeddings = new ArrayList<>(count);
        for (int b = 0; b < count; b++) {
            List<Double> values = new ArrayList<>(dims);
            for (int i = 0; i < dims; i++) {
                values.add((i + 1 + b) * 0.01);
            }
            embeddings.add(Map.of("values", values));
        }
        return objectMapper.writeValueAsString(Map.of("embeddings", embeddings));
    }

    private double euclideanNorm(float[] vector) {
        double sum = 0.0;
        for (float v : vector) {
            sum += (double) v * (double) v;
        }
        return Math.sqrt(sum);
    }

    private String readBody(HttpRequest request) throws Exception {
        HttpRequest.BodyPublisher publisher = request.bodyPublisher().orElseThrow();
        List<ByteBuffer> buffers = new ArrayList<>();
        CountDownLatch latch = new CountDownLatch(1);
        publisher.subscribe(new Flow.Subscriber<>() {
            @Override
            public void onSubscribe(Flow.Subscription subscription) {
                subscription.request(Long.MAX_VALUE);
            }

            @Override
            public void onNext(ByteBuffer item) {
                buffers.add(item);
            }

            @Override
            public void onError(Throwable throwable) {
                latch.countDown();
            }

            @Override
            public void onComplete() {
                latch.countDown();
            }
        });
        assertTrue(latch.await(5, TimeUnit.SECONDS));
        int total = buffers.stream().mapToInt(ByteBuffer::remaining).sum();
        byte[] bytes = new byte[total];
        int offset = 0;
        for (ByteBuffer buf : buffers) {
            int len = buf.remaining();
            buf.get(bytes, offset, len);
            offset += len;
        }
        return new String(bytes, StandardCharsets.UTF_8);
    }
}
