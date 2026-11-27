package com.prep.interview.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Data
@Configuration
@ConfigurationProperties(prefix = "app.ai")
public class AiProviderConfig {

    /**
     * Active AI Provider: "OLLAMA", "GEMINI", or "GROQ"
     */
    private String provider = "OLLAMA";

    /**
     * Active Embedding Provider: "OLLAMA" (local dev) or "GEMINI" (production)
     */
    private String embeddingProvider = "OLLAMA";

    private GroqConfig groq = new GroqConfig();
    private GeminiConfig gemini = new GeminiConfig();
    private OllamaConfig ollama = new OllamaConfig();

    @Data
    public static class GroqConfig {
        private String apiKey = "";
        private String model = "llama-3.3-70b-versatile";
        private String baseUrl = "https://api.groq.com/openai/v1";
        private int timeoutSeconds = 25;
        private double temperature = 0.2;
        private int maxTokens = 2048;
        private boolean geminiFallbackEnabled = true;
    }

    @Data
    public static class GeminiConfig {
        private String apiKey = "";
        private String model = "gemini-3.5-flash-lite";
        private String audioModel = "gemini-3.5-flash";
        private String embeddingModel = "gemini-embedding-001";
        private int embeddingDimensions = 1024;
        private String baseUrl = "https://generativelanguage.googleapis.com";
        private int timeoutSeconds = 20;
    }

    @Data
    public static class OllamaConfig {
        private String baseUrl = "http://localhost:11434";
        private String model = "codellama:latest";
        private int timeoutSeconds = 25;
    }
}
