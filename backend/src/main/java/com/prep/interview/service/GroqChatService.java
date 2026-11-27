package com.prep.interview.service;

import com.prep.interview.config.AiProviderConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.ai.openai.api.OpenAiApi;
import org.springframework.ai.openai.api.ResponseFormat;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.retry.support.RetryTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import java.io.IOException;
import java.net.ConnectException;
import java.net.SocketTimeoutException;
import java.net.http.HttpTimeoutException;
import java.time.Duration;
import java.util.Locale;

/**
 * Spring AI OpenAI-compatible chat client targeting Groq (https://api.groq.com/openai/v1).
 * Chat-only: never registers or invokes any EmbeddingModel.
 */
@Service
public class GroqChatService {

    private static final Logger log = LoggerFactory.getLogger(GroqChatService.class);

    public static final String DEFAULT_MODEL = "llama-3.3-70b-versatile";
    public static final String DEFAULT_BASE_URL = "https://api.groq.com/openai/v1";
    private static final String COMPLETIONS_PATH = "/v1/chat/completions";

    private final AiProviderConfig config;
    private final ChatModel overrideChatModel;

    private volatile ChatModel cachedChatModel;
    private volatile String cachedSignature;

    @Autowired
    public GroqChatService(AiProviderConfig config) {
        this(config, null);
    }

    GroqChatService(AiProviderConfig config, ChatModel overrideChatModel) {
        this.config = config;
        this.overrideChatModel = overrideChatModel;
    }

    public String generate(String systemPrompt, String userPrompt, boolean enforceJsonObject) {
        if (userPrompt == null || userPrompt.isBlank()) {
            throw new IllegalArgumentException("Groq user prompt must not be blank");
        }

        ChatModel chatModel = resolveChatModel();
        String modelName = resolveModel();
        OpenAiChatOptions.Builder optionsBuilder = OpenAiChatOptions.builder()
                .model(modelName)
                .temperature(resolveTemperature())
                .maxTokens(resolveMaxTokens());

        if (enforceJsonObject) {
            optionsBuilder.responseFormat(new ResponseFormat(ResponseFormat.Type.JSON_OBJECT, null));
        }

        long start = System.currentTimeMillis();
        ChatClient.ChatClientRequestSpec spec = ChatClient.create(chatModel).prompt();
        if (systemPrompt != null && !systemPrompt.isBlank()) {
            spec.system(systemPrompt);
        }
        String content = spec
                .user(userPrompt)
                .options(optionsBuilder.build())
                .call()
                .content();
        long duration = System.currentTimeMillis() - start;

        if (content == null || content.isBlank()) {
            throw new RuntimeException("Empty response from Groq (model=" + modelName + ")");
        }

        log.info("Groq call succeeded in {} ms (model={})", duration, modelName);
        return content;
    }

    public boolean isApiKeyConfigured() {
        String key = config != null && config.getGroq() != null ? config.getGroq().getApiKey() : null;
        return key != null && !key.isBlank();
    }

    public String resolveModel() {
        String model = config != null && config.getGroq() != null ? config.getGroq().getModel() : null;
        return (model != null && !model.isBlank()) ? model.trim() : DEFAULT_MODEL;
    }

    /**
     * Spring AI's OpenAiApi appends "/v1/chat/completions" to baseUrl, so a configured endpoint
     * ending in "/v1" is normalized to its root path to avoid "/v1/v1/chat/completions".
     */
    static String normalizeOpenAiRootBaseUrl(String configuredBaseUrl) {
        String url = (configuredBaseUrl != null && !configuredBaseUrl.isBlank())
                ? configuredBaseUrl.trim()
                : DEFAULT_BASE_URL;
        url = url.replaceAll("/+$", "");
        if (url.endsWith("/v1")) {
            url = url.substring(0, url.length() - 3);
        }
        return url;
    }

    /**
     * Identifies temporary Groq failures (429 rate limits, 408/5xx server errors, timeouts,
     * and transient network I/O errors) eligible for controlled single-hop Gemini fallback.
     */
    public static boolean isTransientFailure(Throwable error) {
        Throwable cursor = error;
        int depth = 0;
        while (cursor != null && depth < 12) {
            String simpleName = cursor.getClass().getSimpleName();
            if (simpleName.contains("TransientAiException")) {
                return true;
            }
            if (cursor instanceof HttpServerErrorException
                    || cursor instanceof ResourceAccessException
                    || cursor instanceof SocketTimeoutException
                    || cursor instanceof HttpTimeoutException
                    || cursor instanceof ConnectException) {
                return true;
            }
            if (cursor instanceof HttpClientErrorException clientEx) {
                int code = clientEx.getStatusCode().value();
                if (code == 429 || code == 408) {
                    return true;
                }
            }
            if (cursor instanceof IOException) {
                return true;
            }
            String msg = cursor.getMessage();
            if (msg != null) {
                String lower = msg.toLowerCase(Locale.ROOT);
                if (lower.contains("429") || lower.contains("rate limit") || lower.contains("rate_limit")
                        || lower.contains("timed out") || lower.contains("timeout")
                        || lower.contains("502") || lower.contains("503") || lower.contains("504")
                        || lower.contains("service unavailable") || lower.contains("temporarily unavailable")) {
                    return true;
                }
            }
            cursor = cursor.getCause();
            depth++;
        }
        return false;
    }

    private ChatModel resolveChatModel() {
        if (overrideChatModel != null) {
            requireApiKey();
            return overrideChatModel;
        }

        String apiKey = requireApiKey();
        String rootBaseUrl = normalizeOpenAiRootBaseUrl(config.getGroq().getBaseUrl());
        String model = resolveModel();
        int timeoutSeconds = resolveTimeoutSeconds();
        String signature = rootBaseUrl + "|" + model + "|" + timeoutSeconds + "|" + apiKey.hashCode();

        ChatModel existing = this.cachedChatModel;
        if (existing != null && signature.equals(this.cachedSignature)) {
            return existing;
        }

        synchronized (this) {
            if (this.cachedChatModel != null && signature.equals(this.cachedSignature)) {
                return this.cachedChatModel;
            }

            SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
            requestFactory.setConnectTimeout(Duration.ofSeconds(10));
            requestFactory.setReadTimeout(Duration.ofSeconds(timeoutSeconds));

            OpenAiApi openAiApi = OpenAiApi.builder()
                    .baseUrl(rootBaseUrl)
                    .apiKey(apiKey)
                    .completionsPath(COMPLETIONS_PATH)
                    .restClientBuilder(RestClient.builder().requestFactory(requestFactory))
                    .build();

            OpenAiChatOptions defaultOptions = OpenAiChatOptions.builder()
                    .model(model)
                    .temperature(resolveTemperature())
                    .maxTokens(resolveMaxTokens())
                    .build();

            OpenAiChatModel created = OpenAiChatModel.builder()
                    .openAiApi(openAiApi)
                    .defaultOptions(defaultOptions)
                    .retryTemplate(RetryTemplate.builder().maxAttempts(1).build())
                    .build();

            log.info("Initialized GroqChatService with Spring AI OpenAiChatModel (endpoint={}{}, model={}, timeoutSeconds={})",
                    rootBaseUrl, COMPLETIONS_PATH, model, timeoutSeconds);

            this.cachedChatModel = created;
            this.cachedSignature = signature;
            return created;
        }
    }

    private String requireApiKey() {
        String apiKey = config != null && config.getGroq() != null ? config.getGroq().getApiKey() : null;
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException("GROQ_API_KEY is not configured");
        }
        return apiKey.trim();
    }

    private int resolveTimeoutSeconds() {
        int timeout = config != null && config.getGroq() != null ? config.getGroq().getTimeoutSeconds() : 25;
        return timeout > 0 ? timeout : 25;
    }

    private double resolveTemperature() {
        double temp = config != null && config.getGroq() != null ? config.getGroq().getTemperature() : 0.2;
        return temp >= 0.0 ? temp : 0.2;
    }

    private int resolveMaxTokens() {
        int maxTokens = config != null && config.getGroq() != null ? config.getGroq().getMaxTokens() : 2048;
        return maxTokens > 0 ? maxTokens : 2048;
    }
}
