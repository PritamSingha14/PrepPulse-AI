package com.prep.interview.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.prep.interview.config.AiProviderConfig;
import com.prep.interview.dto.response.AnswerEvaluationResponseDto;
import com.prep.interview.dto.response.CandidateProfileDto;
import com.prep.interview.entity.ImprovementPlanItem;
import com.prep.interview.entity.InterviewAnswer;
import com.prep.interview.entity.InterviewQuestion;
import com.prep.interview.entity.InterviewSession;
import com.prep.interview.enums.DifficultyLevel;
import com.prep.interview.enums.EvaluationStatus;
import com.prep.interview.enums.PracticeMode;
import com.prep.interview.enums.PriorityLevel;
import com.prep.interview.enums.QuestionType;
import com.prep.interview.repository.CandidateQuestionPerformanceRepository;
import com.prep.interview.repository.InterviewQuestionRepository;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.HttpClientErrorException;

import java.io.OutputStream;
import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class UnifiedAiServiceProviderTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    private AiProviderConfig baseConfig(String provider) {
        AiProviderConfig cfg = new AiProviderConfig();
        cfg.setProvider(provider);
        cfg.setEmbeddingProvider("GEMINI");
        cfg.getGroq().setApiKey("test-groq-key");
        cfg.getGroq().setModel("llama-3.3-70b-versatile");
        cfg.getGroq().setGeminiFallbackEnabled(true);
        cfg.getGemini().setApiKey("test-gemini-key");
        cfg.getGemini().setModel("gemini-3.5-flash-lite");
        return cfg;
    }

    @Test
    void groqModeRoutesQuestionGenerationEvaluationAndImprovementPlanThroughGroq() {
        CandidateQuestionPerformanceRepository perfRepo = mock(CandidateQuestionPerformanceRepository.class);
        InterviewQuestionRepository questionRepo = mock(InterviewQuestionRepository.class);
        GroqChatService groqChatService = mock(GroqChatService.class);

        when(groqChatService.generate(anyString(), contains("strict JSON array"), eq(false))).thenReturn("""
                [
                  {
                    "questionText": "How does PostgreSQL MVCC avoid read locks during concurrent writes?",
                    "category": "Skill Mastery: PostgreSQL",
                    "skillKey": "PostgreSQL",
                    "difficulty": "INTERMEDIATE",
                    "options": [
                      {"id": "A", "text": "Maintains row tuple snapshots using xmin/xmax transaction IDs"},
                      {"id": "B", "text": "Locks the entire database"},
                      {"id": "C", "text": "Disables transactions"},
                      {"id": "D", "text": "Stores everything in cookies"}
                    ],
                    "correctOptionId": "A",
                    "sampleAnswer": "MVCC preserves row versions per transaction snapshot."
                  }
                ]
                """);

        when(groqChatService.generate(anyString(), contains("Evaluate the candidate's answer"), eq(true))).thenReturn("""
                {
                  "overallScore": 8.5,
                  "correctnessScore": 9.0,
                  "completenessScore": 8.0,
                  "reasoningScore": 8.5,
                  "clarityScore": 8.5,
                  "strengths": ["Clear explanation of MVCC snapshots", "Mentioned VACUUM cleanup"],
                  "missingConcepts": ["Transaction ID wraparound"],
                  "explanation": "Strong database internals explanation.",
                  "improvedAnswer": "MVCC maintains tuple versions with xmin/xmax and relies on VACUUM to reclaim dead tuples."
                }
                """);

        when(groqChatService.generate(anyString(), contains("improvement plan"), eq(true))).thenReturn("""
                {
                  "items": [
                    {
                      "topic": "PostgreSQL VACUUM & Freeze Mechanics",
                      "reason": "Missed transaction ID wraparound details.",
                      "priority": "HIGH",
                      "suggestedActivity": "Review PostgreSQL Routine Vacuuming docs and test autovacuum settings.",
                      "resourceUrl": "https://www.postgresql.org/docs/current/routine-vacuuming.html"
                    }
                  ]
                }
                """);

        when(groqChatService.generate(eq("sys"), eq("Summarize readiness"), eq(false)))
                .thenReturn("Groq summary ready.");

        UnifiedAiService service = new UnifiedAiService(baseConfig("GROQ"), perfRepo, questionRepo, groqChatService);
        assertEquals("GROQ", service.getActiveProviderName());
        assertEquals("Groq summary ready.", service.generateText("sys", "Summarize readiness"));

        InterviewSession session = new InterviewSession();
        session.setId(UUID.randomUUID());
        session.setPracticeMode(PracticeMode.MCQ);
        session.setDifficulty(DifficultyLevel.INTERMEDIATE);
        session.setTargetRole("Backend Engineer");

        CandidateProfileDto profile = CandidateProfileDto.builder()
                .fullName("Priya Patel")
                .skills(List.of(CandidateProfileDto.CandidateSkillDto.builder().name("PostgreSQL").build()))
                .projects(List.of(CandidateProfileDto.ProjectItemDto.builder().title("OrderFlow").technologies(List.of("Spring Boot", "PostgreSQL")).build()))
                .build();

        List<InterviewQuestion> questions = service.generateInterviewQuestions(session, profile, 3, List.of("PostgreSQL MVCC chunk"));
        assertEquals(3, questions.size());
        assertTrue(questions.get(0).getQuestionText().contains("MVCC"));

        AnswerEvaluationResponseDto.AnswerFeedbackDto feedback = service.evaluateAnswer(
                questions.get(0).getQuestionText(),
                "Postgres keeps old row versions using transaction IDs so readers don't block writers.",
                "MVCC snapshots",
                "TECHNICAL");
        assertEquals(BigDecimal.valueOf(8.5), feedback.getOverallScore());
        assertEquals(List.of("Transaction ID wraparound"), feedback.getMissingConcepts());

        InterviewAnswer ans = new InterviewAnswer();
        ans.setQuestionId(UUID.randomUUID());
        ans.setEvaluationStatus(EvaluationStatus.COMPLETED);
        ans.setScore(BigDecimal.valueOf(5.0));
        questions.get(0).setId(ans.getQuestionId());

        List<ImprovementPlanItem> plan = service.generateImprovementPlan(session, questions, List.of(ans));
        assertEquals(1, plan.size());
        assertEquals("PostgreSQL VACUUM & Freeze Mechanics", plan.get(0).getTopic());
        assertEquals(PriorityLevel.HIGH, plan.get(0).getPriority());
    }

    @Test
    void groqModePerformsControlledSingleHopGeminiFallbackOnRateLimitWithoutCallingOllama() throws Exception {
        HttpServer mockGemini = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        try {
            mockGemini.createContext("/v1beta/models/", exchange -> {
                String respJson = objectMapper.writeValueAsString(Map.of(
                        "candidates", List.of(Map.of(
                                "content", Map.of("parts", List.of(Map.of("text", "Gemini fallback succeeded")))))
                ));
                byte[] bytes = respJson.getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().add("Content-Type", "application/json");
                exchange.sendResponseHeaders(200, bytes.length);
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(bytes);
                }
            });
            mockGemini.start();

            AiProviderConfig cfg = baseConfig("GROQ");
            cfg.getGemini().setBaseUrl("http://127.0.0.1:" + mockGemini.getAddress().getPort());
            cfg.getOllama().setBaseUrl("http://127.0.0.1:19999");

            GroqChatService groqChatService = mock(GroqChatService.class);
            when(groqChatService.generate(anyString(), anyString(), anyBoolean()))
                    .thenThrow(HttpClientErrorException.create(
                            HttpStatus.TOO_MANY_REQUESTS, "Rate Limit", HttpHeaders.EMPTY, new byte[0], StandardCharsets.UTF_8));

            UnifiedAiService service = new UnifiedAiService(
                    cfg,
                    mock(CandidateQuestionPerformanceRepository.class),
                    mock(InterviewQuestionRepository.class),
                    groqChatService);

            String result = service.generateText("sys", "Explain Redis persistence");
            assertEquals("Gemini fallback succeeded", result);
            verify(groqChatService, times(1)).generate(anyString(), anyString(), anyBoolean());
        } finally {
            mockGemini.stop(0);
        }
    }

    @Test
    void groqModeFailsLoudlyOnNonTransientErrorOrMissingFallbackKey() {
        AiProviderConfig cfg = baseConfig("GROQ");
        cfg.getGemini().setApiKey("");

        GroqChatService groqChatService = mock(GroqChatService.class);
        when(groqChatService.generate(anyString(), anyString(), anyBoolean()))
                .thenThrow(HttpClientErrorException.create(
                        HttpStatus.UNAUTHORIZED, "Invalid Groq Key", HttpHeaders.EMPTY, new byte[0], StandardCharsets.UTF_8));

        UnifiedAiService service = new UnifiedAiService(
                cfg,
                mock(CandidateQuestionPerformanceRepository.class),
                mock(InterviewQuestionRepository.class),
                groqChatService);

        RuntimeException ex = assertThrows(RuntimeException.class, () -> service.generateText("sys", "Hello"));
        assertTrue(ex.getMessage().contains("Groq AI completion failed"));
        verify(groqChatService, times(1)).generate(anyString(), anyString(), anyBoolean());
    }

    @Test
    void ollamaModeRemainsIntactForLocalDev() throws Exception {
        HttpServer mockOllama = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        try {
            mockOllama.createContext("/api/generate", exchange -> {
                byte[] bytes = "{\"response\":\"Local Ollama ok\"}".getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().add("Content-Type", "application/json");
                exchange.sendResponseHeaders(200, bytes.length);
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(bytes);
                }
            });
            mockOllama.start();

            AiProviderConfig cfg = baseConfig("OLLAMA");
            cfg.getOllama().setBaseUrl("http://127.0.0.1:" + mockOllama.getAddress().getPort());

            GroqChatService groqChatService = mock(GroqChatService.class);
            UnifiedAiService service = new UnifiedAiService(
                    cfg,
                    mock(CandidateQuestionPerformanceRepository.class),
                    mock(InterviewQuestionRepository.class),
                    groqChatService);

            assertEquals("Local Ollama ok", service.generateText("sys", "Test local Ollama"));
            verifyNoInteractions(groqChatService);
        } finally {
            mockOllama.stop(0);
        }
    }
}
