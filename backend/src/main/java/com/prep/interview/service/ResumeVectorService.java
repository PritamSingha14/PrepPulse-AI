package com.prep.interview.service;

import com.prep.interview.config.AiProviderConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.Filter;
import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class ResumeVectorService {

    private static final Logger log = LoggerFactory.getLogger(ResumeVectorService.class);

    public static final String META_EMBEDDING_PROVIDER = "embeddingProvider";
    public static final String META_EMBEDDING_MODEL = "embeddingModel";
    public static final String PROVIDER_GEMINI = "GEMINI";
    public static final String PROVIDER_OLLAMA = "OLLAMA";

    private final VectorStore vectorStore;
    private final AiProviderConfig aiProviderConfig;

    public ResumeVectorService(@Autowired(required = false) VectorStore vectorStore) {
        this(vectorStore, null);
    }

    @Autowired
    public ResumeVectorService(
            @Autowired(required = false) VectorStore vectorStore,
            @Autowired(required = false) AiProviderConfig aiProviderConfig) {
        this.vectorStore = vectorStore;
        this.aiProviderConfig = aiProviderConfig;
        if (this.vectorStore != null) {
            log.info("ResumeVectorService initialized with Spring AI PGVector VectorStore (embeddingProvider={}, embeddingModel={})",
                    getActiveEmbeddingProvider(), getActiveEmbeddingModel());
        } else {
            log.warn("VectorStore bean not available; semantic retrieval disabled in this context");
        }
    }

    public void storeResumeChunks(UUID candidateProfileId, UUID resumeDocumentId, String rawText) {
        if (vectorStore == null) {
            log.warn("VectorStore not initialized. Skipping embedding storage.");
            return;
        }

        if (rawText == null || rawText.trim().isEmpty()) {
            return;
        }

        String activeProvider = getActiveEmbeddingProvider();
        String activeModel = getActiveEmbeddingModel();

        try {
            log.info("Chunking and storing resume embeddings in PGVector for profile: {}, resume: {} (provider={}, model={})",
                    candidateProfileId, resumeDocumentId, activeProvider, activeModel);
            List<Document> documents = new ArrayList<>();
            String[] paragraphs = rawText.split("\n\n+");

            for (int i = 0; i < paragraphs.length; i++) {
                String para = paragraphs[i].trim();
                if (para.length() < 15) continue;

                String sectionType = detectSectionType(para);

                Map<String, Object> metadata = new HashMap<>();
                metadata.put("candidateId", candidateProfileId != null ? candidateProfileId.toString() : "anonymous");
                metadata.put("candidateProfileId", candidateProfileId != null ? candidateProfileId.toString() : "anonymous");
                metadata.put("resumeId", resumeDocumentId != null ? resumeDocumentId.toString() : "none");
                metadata.put("documentId", resumeDocumentId != null ? resumeDocumentId.toString() : "none");
                metadata.put("chunkIndex", i);
                metadata.put("sectionType", sectionType);
                metadata.put(META_EMBEDDING_PROVIDER, activeProvider);
                metadata.put(META_EMBEDDING_MODEL, activeModel);

                documents.add(new Document(para, metadata));
            }

            if (!documents.isEmpty()) {
                vectorStore.add(documents);
                log.info("Successfully stored {} resume chunks in PGVector table vector_store (candidateId={}, resumeId={}, provider={}, model={})",
                        documents.size(), candidateProfileId, resumeDocumentId, activeProvider, activeModel);
            }
        } catch (Exception e) {
            log.error("[EMBEDDING_STORAGE_FAILED] Failed to store resume chunks in PGVector (candidateProfileId={}, resumeDocumentId={}, provider={}, model={}): {}",
                    candidateProfileId, resumeDocumentId, activeProvider, activeModel, e.getMessage(), e);
            throw new IllegalStateException("Failed to generate or store resume embeddings via " + activeProvider + ": " + e.getMessage(), e);
        }
    }

    private String detectSectionType(String text) {
        String lower = text.toLowerCase();
        if (lower.contains("education") || lower.contains("b.tech") || lower.contains("institute") || lower.contains("college")) {
            return "EDUCATION";
        }
        if (lower.contains("project") || lower.contains("skillspring") || lower.contains("reviewsense") || lower.contains("taskflow") || lower.contains("campusconnect")) {
            return "PROJECTS";
        }
        if (lower.contains("internship") || lower.contains("experience") || lower.contains("bluepeak") || lower.contains("blueoak")) {
            return "EXPERIENCE";
        }
        if (lower.contains("skills") || lower.contains("programming") || lower.contains("technical skills") || lower.contains("frontend") || lower.contains("backend")) {
            return "SKILLS";
        }
        if (lower.contains("summary") || lower.contains("profile") || lower.contains("objective")) {
            return "SUMMARY";
        }
        return "GENERAL";
    }

    public List<Document> findRelevantResumeContext(UUID candidateProfileId, UUID resumeId, String query, int topK) {
        if (vectorStore == null) {
            return Collections.emptyList();
        }

        String activeProvider = getActiveEmbeddingProvider();
        String activeModel = getActiveEmbeddingModel();

        try {
            SearchRequest.Builder requestBuilder = SearchRequest.builder()
                    .query(query)
                    .topK(Math.max(topK * 4, 16))
                    .similarityThreshold(0.2);

            // In GEMINI mode, filter in SQL before LIMIT so incompatible legacy Ollama rows cannot pollute results.
            Filter.Expression sqlFilter = buildProviderIsolationFilter(activeProvider, activeModel, candidateProfileId);
            if (sqlFilter != null) {
                requestBuilder.filterExpression(sqlFilter);
            }

            List<Document> rawResults = vectorStore.similaritySearch(requestBuilder.build());
            return filterCompatibleDocuments(rawResults, candidateProfileId, resumeId, activeProvider, activeModel, topK);
        } catch (Exception e) {
            log.error("[EMBEDDING_RETRIEVAL_FAILED] PGVector similarity search failed (candidateProfileId={}, resumeId={}, provider={}, model={}): {}",
                    candidateProfileId, resumeId, activeProvider, activeModel, e.getMessage(), e);
            throw new IllegalStateException("Failed to retrieve PGVector context via " + activeProvider + ": " + e.getMessage(), e);
        }
    }

    public List<Document> findRelevantResumeContext(UUID candidateProfileId, String query, int topK) {
        return findRelevantResumeContext(candidateProfileId, null, query, topK);
    }

    Filter.Expression buildProviderIsolationFilter(String activeProvider, UUID candidateProfileId) {
        return buildProviderIsolationFilter(activeProvider, getActiveEmbeddingModel(), candidateProfileId);
    }

    Filter.Expression buildProviderIsolationFilter(String activeProvider, String activeModel, UUID candidateProfileId) {
        if (!PROVIDER_GEMINI.equalsIgnoreCase(activeProvider)) {
            return null;
        }
        FilterExpressionBuilder b = new FilterExpressionBuilder();
        var providerAndModel = b.and(
                b.eq(META_EMBEDDING_PROVIDER, PROVIDER_GEMINI),
                b.eq(META_EMBEDDING_MODEL, activeModel)
        );
        if (candidateProfileId != null) {
            return b.and(
                    providerAndModel,
                    b.eq("candidateId", candidateProfileId.toString())
            ).build();
        }
        return providerAndModel.build();
    }

    List<Document> filterCompatibleDocuments(
            List<Document> rawResults,
            UUID candidateProfileId,
            UUID resumeId,
            String activeProvider,
            String activeModel,
            int topK) {

        if (rawResults == null || rawResults.isEmpty()) {
            return Collections.emptyList();
        }

        return rawResults.stream()
                .filter(doc -> {
                    Map<String, Object> meta = doc.getMetadata();
                    if (meta == null) return false;

                    Object rawCandidateId = meta.getOrDefault("candidateId", meta.get("candidateProfileId"));
                    Object rawResumeId = meta.getOrDefault("resumeId", meta.get("documentId"));
                    String cId = rawCandidateId != null ? String.valueOf(rawCandidateId) : "";
                    String rId = rawResumeId != null ? String.valueOf(rawResumeId) : "";

                    boolean matchesCandidate = candidateProfileId == null || candidateProfileId.toString().equalsIgnoreCase(cId);
                    boolean matchesResume = resumeId == null || "none".equalsIgnoreCase(rId) || resumeId.toString().equalsIgnoreCase(rId);
                    if (!matchesCandidate || !matchesResume) {
                        return false;
                    }

                    Object rawDocProvider = meta.get(META_EMBEDDING_PROVIDER);
                    Object rawDocModel = meta.get(META_EMBEDDING_MODEL);
                    String docProvider = rawDocProvider != null ? String.valueOf(rawDocProvider) : "";
                    String docModel = rawDocModel != null ? String.valueOf(rawDocModel) : "";

                    if (PROVIDER_GEMINI.equalsIgnoreCase(activeProvider)) {
                        // Strictly reject legacy untagged or Ollama vectors in Gemini semantic search
                        return PROVIDER_GEMINI.equalsIgnoreCase(docProvider)
                                && activeModel.equalsIgnoreCase(docModel);
                    } else {
                        // Local OLLAMA mode accepts OLLAMA-tagged vectors and legacy pre-tag Ollama rows
                        return docProvider.isBlank() || PROVIDER_OLLAMA.equalsIgnoreCase(docProvider);
                    }
                })
                .limit(topK)
                .toList();
    }

    String getActiveEmbeddingProvider() {
        String provider = aiProviderConfig != null ? aiProviderConfig.getEmbeddingProvider() : null;
        return (provider != null && !provider.isBlank()) ? provider.trim().toUpperCase(Locale.ROOT) : PROVIDER_OLLAMA;
    }

    String getActiveEmbeddingModel() {
        if (PROVIDER_GEMINI.equalsIgnoreCase(getActiveEmbeddingProvider())) {
            String model = aiProviderConfig != null && aiProviderConfig.getGemini() != null
                    ? aiProviderConfig.getGemini().getEmbeddingModel()
                    : null;
            return (model != null && !model.isBlank()) ? model.trim() : "gemini-embedding-001";
        }
        return "mxbai-embed-large:latest";
    }
}
