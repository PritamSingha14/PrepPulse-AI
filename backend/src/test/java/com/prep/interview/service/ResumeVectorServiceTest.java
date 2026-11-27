package com.prep.interview.service;

import com.prep.interview.config.AiProviderConfig;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.Filter;
import org.springframework.ai.vectorstore.pgvector.PgVectorFilterExpressionConverter;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ResumeVectorServiceTest {

    private AiProviderConfig configFor(String embeddingProvider) {
        AiProviderConfig cfg = new AiProviderConfig();
        cfg.setEmbeddingProvider(embeddingProvider);
        cfg.getGemini().setEmbeddingModel("gemini-embedding-001");
        cfg.getGemini().setEmbeddingDimensions(1024);
        return cfg;
    }

    @Test
    @SuppressWarnings("unchecked")
    void storeResumeChunksTagsProviderAndModelMetadata() {
        VectorStore vectorStore = mock(VectorStore.class);
        ResumeVectorService service = new ResumeVectorService(vectorStore, configFor("GEMINI"));
        UUID candidateId = UUID.randomUUID();
        UUID resumeId = UUID.randomUUID();

        service.storeResumeChunks(
                candidateId,
                resumeId,
                "Technical Skills: Java 21, Spring Boot, PostgreSQL, pgvector\n\nExperience: Built cloud-native interview platform."
        );

        ArgumentCaptor<List<Document>> docsCaptor = ArgumentCaptor.forClass(List.class);
        verify(vectorStore).add(docsCaptor.capture());
        List<Document> stored = docsCaptor.getValue();
        assertEquals(2, stored.size());
        for (Document doc : stored) {
            assertEquals("GEMINI", doc.getMetadata().get(ResumeVectorService.META_EMBEDDING_PROVIDER));
            assertEquals("gemini-embedding-001", doc.getMetadata().get(ResumeVectorService.META_EMBEDDING_MODEL));
            assertEquals(candidateId.toString(), doc.getMetadata().get("candidateId"));
            assertEquals(resumeId.toString(), doc.getMetadata().get("resumeId"));
        }
    }

    @Test
    void geminiModeIsolatesLegacyAndOllamaVectorsWithoutDeletingData() {
        VectorStore vectorStore = mock(VectorStore.class);
        ResumeVectorService service = new ResumeVectorService(vectorStore, configFor("GEMINI"));
        UUID candidateId = UUID.randomUUID();

        Document legacyUntaggedDoc = new Document("Legacy untagged Ollama chunk",
                Map.of("candidateId", candidateId.toString()));
        Document ollamaTaggedDoc = new Document("Explicit Ollama chunk",
                Map.of("candidateId", candidateId.toString(),
                        ResumeVectorService.META_EMBEDDING_PROVIDER, "OLLAMA",
                        ResumeVectorService.META_EMBEDDING_MODEL, "mxbai-embed-large:latest"));
        Document geminiDoc = new Document("Current Gemini chunk",
                Map.of("candidateId", candidateId.toString(),
                        ResumeVectorService.META_EMBEDDING_PROVIDER, "GEMINI",
                        ResumeVectorService.META_EMBEDDING_MODEL, "gemini-embedding-001"));

        when(vectorStore.similaritySearch(any(SearchRequest.class)))
                .thenReturn(List.of(legacyUntaggedDoc, ollamaTaggedDoc, geminiDoc));

        List<Document> results = service.findRelevantResumeContext(candidateId, "Spring Boot experience", 5);
        assertEquals(1, results.size());
        assertEquals("Current Gemini chunk", results.get(0).getText());

        ArgumentCaptor<SearchRequest> reqCaptor = ArgumentCaptor.forClass(SearchRequest.class);
        verify(vectorStore).similaritySearch(reqCaptor.capture());
        Filter.Expression filter = reqCaptor.getValue().getFilterExpression();
        assertNotNull(filter, "SQL FilterExpression must be attached in GEMINI mode to isolate legacy Ollama rows");

        String sqlJsonPath = new PgVectorFilterExpressionConverter().convertExpression(filter);
        assertTrue(sqlJsonPath.contains("$.embeddingProvider == \"GEMINI\""), "Unexpected JSONPath: " + sqlJsonPath);
        assertTrue(sqlJsonPath.contains("$.embeddingModel == \"gemini-embedding-001\""), "Unexpected JSONPath: " + sqlJsonPath);
        assertTrue(sqlJsonPath.contains("$.candidateId == \"" + candidateId + "\""), "Unexpected JSONPath: " + sqlJsonPath);
    }

    @Test
    void ollamaModePreservesLocalUntaggedAndOllamaVectors() {
        VectorStore vectorStore = mock(VectorStore.class);
        ResumeVectorService service = new ResumeVectorService(vectorStore, configFor("OLLAMA"));
        UUID candidateId = UUID.randomUUID();

        Document legacyUntaggedDoc = new Document("Legacy local Ollama chunk",
                Map.of("candidateId", candidateId.toString()));
        Document ollamaDoc = new Document("Tagged local Ollama chunk",
                Map.of("candidateId", candidateId.toString(),
                        ResumeVectorService.META_EMBEDDING_PROVIDER, "OLLAMA",
                        ResumeVectorService.META_EMBEDDING_MODEL, "mxbai-embed-large:latest"));
        Document geminiDoc = new Document("Gemini chunk",
                Map.of("candidateId", candidateId.toString(),
                        ResumeVectorService.META_EMBEDDING_PROVIDER, "GEMINI",
                        ResumeVectorService.META_EMBEDDING_MODEL, "gemini-embedding-001"));

        when(vectorStore.similaritySearch(any(SearchRequest.class)))
                .thenReturn(List.of(legacyUntaggedDoc, ollamaDoc, geminiDoc));

        List<Document> results = service.findRelevantResumeContext(candidateId, "Java skills", 5);
        assertEquals(2, results.size());
        assertNull(service.buildProviderIsolationFilter("OLLAMA", candidateId));
    }

    @Test
    void failuresLogAndPropagateInsteadOfSilentSwallow() {
        VectorStore vectorStore = mock(VectorStore.class);
        doThrow(new RuntimeException("Gemini API quota exceeded")).when(vectorStore).add(any());
        when(vectorStore.similaritySearch(any(SearchRequest.class)))
                .thenThrow(new RuntimeException("Vector query failure"));

        ResumeVectorService service = new ResumeVectorService(vectorStore, configFor("GEMINI"));
        UUID candidateId = UUID.randomUUID();
        UUID resumeId = UUID.randomUUID();

        IllegalStateException storeEx = assertThrows(IllegalStateException.class,
                () -> service.storeResumeChunks(candidateId, resumeId, "Experience: Microservices developer with 4 years of Java."));
        assertTrue(storeEx.getMessage().contains("GEMINI"));

        IllegalStateException searchEx = assertThrows(IllegalStateException.class,
                () -> service.findRelevantResumeContext(candidateId, "Java microservices", 3));
        assertTrue(searchEx.getMessage().contains("GEMINI"));
    }
}
