package com.prep.interview.service;

import com.prep.interview.config.AiProviderConfig;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.ai.openai.api.ResponseFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;

import java.net.SocketTimeoutException;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class GroqChatServiceTest {

    private AiProviderConfig createGroqConfig(String apiKey, String model) {
        AiProviderConfig config = new AiProviderConfig();
        config.setProvider("GROQ");
        config.getGroq().setApiKey(apiKey);
        config.getGroq().setModel(model);
        config.getGroq().setBaseUrl("https://api.groq.com/openai/v1");
        config.getGroq().setTimeoutSeconds(25);
        config.getGroq().setTemperature(0.2);
        config.getGroq().setMaxTokens(2048);
        return config;
    }

    @Test
    void normalizesGroqOpenAiBaseUrlWithoutDoubleV1() {
        assertEquals("https://api.groq.com/openai",
                GroqChatService.normalizeOpenAiRootBaseUrl("https://api.groq.com/openai/v1"));
        assertEquals("https://api.groq.com/openai",
                GroqChatService.normalizeOpenAiRootBaseUrl("https://api.groq.com/openai/v1/"));
        assertEquals("https://api.groq.com/openai",
                GroqChatService.normalizeOpenAiRootBaseUrl("https://api.groq.com/openai"));
    }

    @Test
    void callsSpringAiChatModelWithConfiguredModelAndJsonFormat() {
        ChatModel mockChatModel = mock(ChatModel.class);
        when(mockChatModel.call(any(Prompt.class)))
                .thenReturn(new ChatResponse(List.of(new Generation(new AssistantMessage("{\"ok\":true}")))));

        GroqChatService service = new GroqChatService(
                createGroqConfig("test-groq-key", "llama-3.3-70b-versatile"),
                mockChatModel);

        String result = service.generate("System rules", "Return JSON status", true);
        assertEquals("{\"ok\":true}", result);

        ArgumentCaptor<Prompt> promptCaptor = ArgumentCaptor.forClass(Prompt.class);
        verify(mockChatModel).call(promptCaptor.capture());
        OpenAiChatOptions options = assertInstanceOf(OpenAiChatOptions.class, promptCaptor.getValue().getOptions());
        assertEquals("llama-3.3-70b-versatile", options.getModel());
        assertEquals(0.2, options.getTemperature());
        assertEquals(2048, options.getMaxTokens());
        assertNotNull(options.getResponseFormat());
        assertEquals(ResponseFormat.Type.JSON_OBJECT, options.getResponseFormat().getType());
    }

    @Test
    void throwsExplicitlyWhenGroqApiKeyMissing() {
        ChatModel mockChatModel = mock(ChatModel.class);
        GroqChatService service = new GroqChatService(
                createGroqConfig("   ", "llama-3.3-70b-versatile"),
                mockChatModel);

        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> service.generate("sys", "user", false));
        assertTrue(ex.getMessage().contains("GROQ_API_KEY"));
        verifyNoInteractions(mockChatModel);
    }

    @Test
    void classifiesTransientVsNonTransientErrorsAccurately() {
        HttpClientErrorException tooManyRequests = HttpClientErrorException.create(
                HttpStatus.TOO_MANY_REQUESTS, "Too Many Requests", HttpHeaders.EMPTY, new byte[0], StandardCharsets.UTF_8);
        HttpServerErrorException serviceUnavailable = HttpServerErrorException.create(
                HttpStatus.SERVICE_UNAVAILABLE, "Service Unavailable", HttpHeaders.EMPTY, new byte[0], StandardCharsets.UTF_8);
        HttpClientErrorException unauthorized = HttpClientErrorException.create(
                HttpStatus.UNAUTHORIZED, "Unauthorized", HttpHeaders.EMPTY, new byte[0], StandardCharsets.UTF_8);

        assertTrue(GroqChatService.isTransientFailure(tooManyRequests));
        assertTrue(GroqChatService.isTransientFailure(serviceUnavailable));
        assertTrue(GroqChatService.isTransientFailure(new SocketTimeoutException("read timed out")));
        assertTrue(GroqChatService.isTransientFailure(new HttpTimeoutException("request timed out")));

        assertFalse(GroqChatService.isTransientFailure(unauthorized));
        assertFalse(GroqChatService.isTransientFailure(new IllegalStateException("GROQ_API_KEY is not configured")));
    }
}
