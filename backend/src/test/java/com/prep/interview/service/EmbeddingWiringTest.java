package com.prep.interview.service;

import com.prep.interview.Application;
import com.prep.interview.config.AiProviderConfig;
import org.junit.jupiter.api.Test;
import org.springframework.ai.autoconfigure.ollama.OllamaAutoConfiguration;
import org.springframework.ai.autoconfigure.openai.OpenAiAutoConfiguration;
import org.springframework.ai.autoconfigure.vectorstore.pgvector.PgVectorStoreAutoConfiguration;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.ollama.OllamaEmbeddingModel;
import org.springframework.ai.openai.OpenAiEmbeddingModel;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.pgvector.PgVectorStore;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.web.client.RestClientAutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

class EmbeddingWiringTest {

    @Configuration
    @EnableConfigurationProperties(AiProviderConfig.class)
    @Import({GroqChatService.class, GeminiEmbeddingModel.class, ResumeVectorService.class})
    static class TestEmbeddingConfig {
    }

    private ApplicationContextRunner baseRunner() {
        return new ApplicationContextRunner()
                .withInitializer(new ConfigDataApplicationContextInitializer())
                .withConfiguration(AutoConfigurations.of(
                        RestClientAutoConfiguration.class,
                        OllamaAutoConfiguration.class,
                        PgVectorStoreAutoConfiguration.class
                ))
                .withUserConfiguration(TestEmbeddingConfig.class)
                .withBean(JdbcTemplate.class, () -> mock(JdbcTemplate.class));
    }

    @Test
    void applicationExcludesOpenAiAutoConfigurationSoModerationAndEmbeddingBeansDoNotConflict() {
        SpringBootApplication annotation = Application.class.getAnnotation(SpringBootApplication.class);
        assertNotNull(annotation);
        assertTrue(java.util.Arrays.asList(annotation.exclude()).contains(OpenAiAutoConfiguration.class));
    }

    @Test
    void prodProfileWiresGeminiEmbeddingModelIntoPgVectorStoreWithoutOllama() {
        baseRunner()
                .withPropertyValues(
                        "spring.profiles.active=prod",
                        "SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/postgres",
                        "SPRING_DATASOURCE_USERNAME=postgres",
                        "SPRING_DATASOURCE_PASSWORD=dummy",
                        "GROQ_API_KEY=test-prod-groq-key",
                        "GEMINI_API_KEY=test-prod-key",
                        "OLLAMA_BASE_URL=http://127.0.0.1:19999"
                )
                .run(context -> {
                    assertNull(context.getStartupFailure(), "Context should start cleanly in prod profile without Ollama");
                    assertEquals(1, context.getBeansOfType(GeminiEmbeddingModel.class).size());
                    assertTrue(context.getBeansOfType(OpenAiEmbeddingModel.class).isEmpty(),
                            "OpenAiEmbeddingModel must stay disabled so embeddings never route to Groq");

                    AiProviderConfig cfg = context.getBean(AiProviderConfig.class);
                    assertEquals("GROQ", cfg.getProvider());
                    assertEquals("GEMINI", cfg.getEmbeddingProvider());
                    assertEquals("https://api.groq.com/openai/v1", cfg.getGroq().getBaseUrl());

                    GroqChatService groqChatService = context.getBean(GroqChatService.class);
                    assertEquals("llama-3.3-70b-versatile", groqChatService.resolveModel());
                    assertTrue(groqChatService.isApiKeyConfigured());

                    EmbeddingModel primary = context.getBean(EmbeddingModel.class);
                    assertInstanceOf(GeminiEmbeddingModel.class, primary);
                    assertEquals(1024, primary.dimensions());

                    VectorStore vectorStore = context.getBean(VectorStore.class);
                    assertInstanceOf(PgVectorStore.class, vectorStore);

                    ResumeVectorService vectorService = context.getBean(ResumeVectorService.class);
                    assertEquals("GEMINI", vectorService.getActiveEmbeddingProvider());
                    assertEquals("gemini-embedding-001", vectorService.getActiveEmbeddingModel());
                });
    }

    @Test
    void defaultLocalProfileWiresOllamaEmbeddingModelAndDisablesGeminiBean() {
        baseRunner()
                .withPropertyValues(
                        "PGVECTOR_INIT_SCHEMA=false"
                )
                .run(context -> {
                    assertNull(context.getStartupFailure(), "Local dev profile should start cleanly");
                    assertTrue(context.getBeansOfType(GeminiEmbeddingModel.class).isEmpty());
                    assertTrue(context.getBeansOfType(OpenAiEmbeddingModel.class).isEmpty());

                    EmbeddingModel primary = context.getBean(EmbeddingModel.class);
                    assertInstanceOf(OllamaEmbeddingModel.class, primary);

                    VectorStore vectorStore = context.getBean(VectorStore.class);
                    assertInstanceOf(PgVectorStore.class, vectorStore);

                    ResumeVectorService vectorService = context.getBean(ResumeVectorService.class);
                    assertEquals("OLLAMA", vectorService.getActiveEmbeddingProvider());
                    assertEquals("mxbai-embed-large:latest", vectorService.getActiveEmbeddingModel());
                });
    }
}
