package com.prep.interview.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.prep.interview.config.AiProviderConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Base64;
import java.util.List;
import java.util.Map;

@Service
public class AudioTranscriptionService {

    private static final Logger log = LoggerFactory.getLogger(AudioTranscriptionService.class);

    private final AiProviderConfig config;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final HttpClient httpClient;

    public AudioTranscriptionService(AiProviderConfig config) {
        this.config = config;
        this.httpClient = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofSeconds(30))
                .build();
    }

    public String transcribeAudio(byte[] audioBytes, String mimeType) {
        return transcribeAudio(audioBytes, mimeType, null, null, null);
    }

    public String transcribeAudio(
            byte[] audioBytes,
            String mimeType,
            String technicalContext,
            String candidateSkills,
            String questionContext) {

        if (audioBytes == null || audioBytes.length == 0) {
            return "";
        }

        String actualMime = (mimeType != null && !mimeType.isBlank() && !mimeType.equalsIgnoreCase("application/octet-stream"))
                ? mimeType : "audio/webm";
        if (actualMime.contains(";")) {
            actualMime = actualMime.split(";")[0].trim();
        }

        // Auto-detect WAV format if RIFF header is present
        if (audioBytes.length > 12 && audioBytes[0] == 'R' && audioBytes[1] == 'I' && audioBytes[2] == 'F' && audioBytes[3] == 'F') {
            actualMime = "audio/wav";
        }

        String base64Audio = Base64.getEncoder().encodeToString(audioBytes);
        String apiKey = config.getGemini().getApiKey();
        if (apiKey == null || apiKey.isBlank()) {
            log.warn("GEMINI_API_KEY is not configured; audio transcription skipped.");
            return "";
        }
        String baseUrl = config.getGemini().getBaseUrl();
        String model = (config.getGemini().getAudioModel() != null && !config.getGemini().getAudioModel().isBlank())
                ? config.getGemini().getAudioModel()
                : "gemini-3.5-flash";

        String url = String.format("%s/v1beta/models/%s:generateContent?key=%s", baseUrl, model, apiKey);

        Map<String, Object> inlineData = Map.of(
                "mime_type", actualMime,
                "data", base64Audio
        );
        Map<String, Object> audioPart = Map.of("inline_data", inlineData);

        StringBuilder promptBuilder = new StringBuilder();
        promptBuilder.append("You are an expert audio transcriber specializing in engineering technical mock interviews.\n");
        promptBuilder.append("The speaker may speak in Indian English, British English, American English, or non-native English, with fast, slow, quiet, or conversational pacing.\n\n");

        promptBuilder.append("MANDATORY TRANSCRIPTION PRINCIPLES:\n");
        promptBuilder.append("1. STRICT VERBATIM FIDELITY: Transcribe what the candidate actually spoke without omission or rewriting.\n");
        promptBuilder.append("   - If the candidate repeats words (e.g., 'I think, I think the main advantage...', 'Java is... Java supports...'), PRESERVE EVERY REPETITION verbatim. Never deduplicate repeated words or phrases.\n");
        promptBuilder.append("   - If the candidate stutters, self-corrects, restarts a sentence, or uses filler words (e.g., 'umm', 'uhh', 'like', 'actually', 'basically', 'I mean'), PRESERVE THEM verbatim.\n");
        promptBuilder.append("   - Do not summarize, sanitize, clean up, or rewrite into formal written prose. Retain natural conversational speech.\n\n");

        promptBuilder.append("2. DOMAIN TECHNICAL ACCURACY: Accurately capture technical engineering vocabulary:\n");
        promptBuilder.append("   - Common stack: Java, JavaScript, TypeScript, Python, C++, SQL, NoSQL, Spring Boot, Spring AI, PostgreSQL, PGVector, MySQL, MongoDB, Redis, Kafka, Kubernetes, Docker, React, Next.js, Node.js, Express, FastAPI, Postman, Git, GitHub Actions, AWS, Linux.\n");
        promptBuilder.append("   - Concepts: REST API, Microservices, Multithreading, Concurrency, JVM, Garbage Collection, Object-Oriented Programming, Data Structures and Algorithms, RAG (Retrieval-Augmented Generation), Large Language Models, Embeddings, Vector Database, Model Context Protocol.\n\n");

        if (technicalContext != null && !technicalContext.isBlank()) {
            promptBuilder.append("Domain Vocabulary Focus: ").append(technicalContext).append("\n");
        }
        if (candidateSkills != null && !candidateSkills.isBlank()) {
            promptBuilder.append("Candidate Resume Technologies: ").append(candidateSkills).append("\n");
        }
        if (questionContext != null && !questionContext.isBlank()) {
            promptBuilder.append("Interview Question Context: ").append(questionContext).append("\n");
        }

        promptBuilder.append("\n3. OUTPUT FORMAT:\n");
        promptBuilder.append("   - Return ONLY the exact transcribed text.\n");
        promptBuilder.append("   - Do not include timestamps, speaker tags, markdown fences, quotation marks, or meta-commentary.\n");
        promptBuilder.append("   - If the audio contains only absolute silence or background static without any discernible voice, respond with '[No speech detected]'.");

        Map<String, Object> promptPart = Map.of("text", promptBuilder.toString());
        Map<String, Object> contentObj = Map.of("parts", List.of(audioPart, promptPart));
        Map<String, Object> bodyObj = Map.of("contents", List.of(contentObj));

        try {
            String jsonPayload = objectMapper.writeValueAsString(bodyObj);
            long start = System.currentTimeMillis();
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .header("Content-Type", "application/json")
                    .timeout(Duration.ofSeconds(35))
                    .POST(HttpRequest.BodyPublishers.ofString(jsonPayload))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            long duration = System.currentTimeMillis() - start;

            if (response.statusCode() == 200) {
                JsonNode root = objectMapper.readTree(response.body());
                JsonNode candidates = root.path("candidates");
                if (candidates.isArray() && !candidates.isEmpty()) {
                    JsonNode parts = candidates.get(0).path("content").path("parts");
                    if (parts.isArray() && !parts.isEmpty()) {
                        String transcript = parts.get(0).path("text").asText("").trim();
                        log.info("Gemini audio transcription succeeded in {} ms ({} bytes, result length: {})",
                                duration, audioBytes.length, transcript.length());
                        if (transcript.equalsIgnoreCase("[No speech detected]")) {
                            return "";
                        }
                        return transcript;
                    }
                }
            } else {
                log.warn("Gemini audio transcription HTTP {}: {}", response.statusCode(), response.body());
            }
        } catch (Exception e) {
            log.error("Failed to transcribe audio via Gemini: {}", e.getMessage());
        }

        return "";
    }
}
