package com.prep.interview.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class ResumeVectorService {

    private static final Logger log = LoggerFactory.getLogger(ResumeVectorService.class);

    private final VectorStore vectorStore;

    @Autowired
    public ResumeVectorService(@Autowired(required = false) VectorStore vectorStore) {
        this.vectorStore = vectorStore;
        if (this.vectorStore != null) {
            log.info("ResumeVectorService initialized with Spring AI PGVector VectorStore");
        } else {
            log.warn("VectorStore bean not available; semantic retrieval fallback will be used");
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

        try {
            log.info("Chunking and storing resume embeddings in PGVector for profile: {}, resume: {}",
                    candidateProfileId, resumeDocumentId);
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

                documents.add(new Document(para, metadata));
            }

            if (!documents.isEmpty()) {
                vectorStore.add(documents);
                log.info("Successfully stored {} resume chunks in PGVector table vector_store (candidateId={}, resumeId={})",
                        documents.size(), candidateProfileId, resumeDocumentId);
            }
        } catch (Exception e) {
            log.error("Failed to store resume chunks in PGVector: {}", e.getMessage(), e);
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

        try {
            SearchRequest request = SearchRequest.builder()
                    .query(query)
                    .topK(Math.max(topK * 4, 12))
                    .similarityThreshold(0.2)
                    .build();

            List<Document> rawResults = vectorStore.similaritySearch(request);

            // Strictly filter by candidateId and/or resumeId to prevent any candidate cross-leakage
            return rawResults.stream()
                    .filter(doc -> {
                        Map<String, Object> meta = doc.getMetadata();
                        if (meta == null) return false;
                        String cId = String.valueOf(meta.getOrDefault("candidateId", meta.get("candidateProfileId")));
                        String rId = String.valueOf(meta.getOrDefault("resumeId", meta.get("documentId")));

                        boolean matchesCandidate = candidateProfileId == null || candidateProfileId.toString().equalsIgnoreCase(cId);
                        boolean matchesResume = resumeId == null || "none".equalsIgnoreCase(rId) || resumeId.toString().equalsIgnoreCase(rId);
                        return matchesCandidate && matchesResume;
                    })
                    .limit(topK)
                    .toList();
        } catch (Exception e) {
            log.warn("PGVector similarity search error: {}. Proceeding without vector context.", e.getMessage());
            return Collections.emptyList();
        }
    }

    public List<Document> findRelevantResumeContext(UUID candidateProfileId, String query, int topK) {
        return findRelevantResumeContext(candidateProfileId, null, query, topK);
    }
}
