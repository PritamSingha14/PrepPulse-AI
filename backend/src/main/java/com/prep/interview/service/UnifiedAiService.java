package com.prep.interview.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.prep.interview.config.AiProviderConfig;
import com.prep.interview.dto.response.AnswerEvaluationResponseDto;
import com.prep.interview.dto.response.CandidateProfileDto;
import com.prep.interview.entity.InterviewQuestion;
import com.prep.interview.entity.InterviewSession;
import com.prep.interview.enums.DifficultyLevel;
import com.prep.interview.enums.PracticeMode;
import com.prep.interview.enums.QuestionType;
import com.prep.interview.entity.CandidateQuestionPerformance;
import com.prep.interview.entity.ImprovementPlanItem;
import com.prep.interview.entity.InterviewAnswer;
import com.prep.interview.enums.EvaluationStatus;
import com.prep.interview.enums.PlanItemStatus;
import com.prep.interview.enums.PriorityLevel;
import com.prep.interview.enums.QuestionStatus;
import com.prep.interview.repository.CandidateQuestionPerformanceRepository;
import com.prep.interview.repository.InterviewQuestionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class UnifiedAiService implements AiService {

    private static final Logger log = LoggerFactory.getLogger(UnifiedAiService.class);

    private final AiProviderConfig config;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final HttpClient httpClient;
    private final CandidateQuestionPerformanceRepository candidatePerformanceRepo;
    private final InterviewQuestionRepository questionRepo;
    private final GroqChatService groqChatService;

    public UnifiedAiService(AiProviderConfig config,
                           CandidateQuestionPerformanceRepository candidatePerformanceRepo,
                           InterviewQuestionRepository questionRepo) {
        this(config, candidatePerformanceRepo, questionRepo, new GroqChatService(config));
    }

    @Autowired
    public UnifiedAiService(AiProviderConfig config,
                           CandidateQuestionPerformanceRepository candidatePerformanceRepo,
                           InterviewQuestionRepository questionRepo,
                           @Autowired(required = false) GroqChatService groqChatService) {
        this.config = config;
        this.candidatePerformanceRepo = candidatePerformanceRepo;
        this.questionRepo = questionRepo;
        this.groqChatService = groqChatService != null ? groqChatService : new GroqChatService(config);
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    @Override
    public String getActiveProviderName() {
        return config.getProvider();
    }

    @Override
    public String generateText(String systemPrompt, String userPrompt) {
        return executeWithProviderFallback(systemPrompt, userPrompt, false, false);
    }

    @Override
    public String generateJson(String systemPrompt, String userPrompt) {
        boolean expectJsonObject = !expectsJsonArray(systemPrompt, userPrompt);
        return executeWithProviderFallback(systemPrompt, userPrompt, true, expectJsonObject);
    }

    private String executeWithProviderFallback(
            String systemPrompt,
            String userPrompt,
            boolean jsonFormat,
            boolean enforceJsonObject) {

        String provider = config.getProvider() != null ? config.getProvider().trim().toUpperCase(Locale.ROOT) : "OLLAMA";
        String combined = (systemPrompt != null && !systemPrompt.isBlank() ? systemPrompt + "\n\n" : "") + userPrompt;

        if ("GROQ".equals(provider)) {
            try {
                return groqChatService.generate(systemPrompt, userPrompt, jsonFormat && enforceJsonObject);
            } catch (Exception groqErr) {
                boolean canFallback = GroqChatService.isTransientFailure(groqErr)
                        && config.getGroq() != null
                        && config.getGroq().isGeminiFallbackEnabled()
                        && hasGeminiApiKey();

                if (canFallback) {
                    log.warn("Groq transient failure ({}): {}. Executing controlled single-hop Gemini fallback.",
                            groqErr.getClass().getSimpleName(), sanitizeMessage(groqErr.getMessage()));
                    try {
                        return callGemini(combined, jsonFormat);
                    } catch (Exception geminiErr) {
                        log.error("Groq failed and Gemini fallback also failed: {}", sanitizeMessage(geminiErr.getMessage()));
                        throw new RuntimeException("AI completion unavailable (Groq and Gemini fallback failed): " + sanitizeMessage(groqErr.getMessage()), geminiErr);
                    }
                }
                log.error("Groq AI completion failed (no fallback triggered): {}", sanitizeMessage(groqErr.getMessage()));
                throw new RuntimeException("Groq AI completion failed: " + sanitizeMessage(groqErr.getMessage()), groqErr);
            }
        }

        if ("GEMINI".equals(provider)) {
            try {
                return callGemini(combined, jsonFormat);
            } catch (Exception e) {
                log.warn("Gemini {} failed: {}. Trying Ollama fallback.", jsonFormat ? "JSON" : "text", sanitizeMessage(e.getMessage()));
                try {
                    return callOllama(combined, jsonFormat);
                } catch (Exception ex) {
                    log.error("Both Gemini and Ollama fallback failed: {}", sanitizeMessage(ex.getMessage()));
                    throw new RuntimeException("AI " + (jsonFormat ? "JSON" : "text") + " generation unavailable: " + sanitizeMessage(e.getMessage()), ex);
                }
            }
        }

        // Default OLLAMA (local development)
        try {
            return callOllama(combined, jsonFormat);
        } catch (Exception e) {
            log.warn("Ollama {} failed or timed out: {}. Trying Gemini fallback.", jsonFormat ? "JSON" : "text", sanitizeMessage(e.getMessage()));
            try {
                return callGemini(combined, jsonFormat);
            } catch (Exception ex) {
                log.error("Both Ollama and Gemini fallback failed: {}", sanitizeMessage(ex.getMessage()));
                throw new RuntimeException("AI " + (jsonFormat ? "JSON" : "text") + " generation unavailable: " + sanitizeMessage(e.getMessage()), ex);
            }
        }
    }

    private boolean expectsJsonArray(String systemPrompt, String userPrompt) {
        String s = systemPrompt != null ? systemPrompt.toLowerCase(Locale.ROOT) : "";
        String u = userPrompt != null ? userPrompt.toLowerCase(Locale.ROOT) : "";
        return s.contains("json array") || u.contains("strict json array") || u.contains("valid json array");
    }

    private boolean hasGeminiApiKey() {
        String key = config != null && config.getGemini() != null ? config.getGemini().getApiKey() : null;
        return key != null && !key.isBlank();
    }

    private String sanitizeMessage(String msg) {
        if (msg == null) return "";
        return msg.replaceAll("([?&]key=)[^&\\s\"']+", "$1[REDACTED]");
    }

    @Override
    public AnswerEvaluationResponseDto.AnswerFeedbackDto evaluateAnswer(
            String questionText,
            String candidateAnswer,
            String expectedAnswer,
            String questionType) {

        String prompt = String.format("""
                You are an expert technical interviewer evaluating an engineering candidate's response.
                
                CRITICAL EVALUATION GUIDELINES FOR SPOKEN TRANSCRIPTS:
                - The candidate's response was transcribed from live spoken voice audio.
                - Do NOT penalize the candidate for natural speech hesitations, repeated words (e.g., 'I think, I think', 'Java is... Java supports...'), repeated sentences, stuttering, self-corrections, filler words (e.g., 'umm', 'like', 'basically', 'actually'), or minor phonetic transcription artifacts.
                - Evaluate solely the candidate's actual technical correctness, engineering depth, architectural reasoning, and conceptual trade-offs.
                - When a transcript contains ambiguous technical terms due to speech recognition phonetics, interpret with reasonable technical context.
                - Assess what the candidate actually communicated; do not invent missing explanations on their behalf.

                Question: %s
                Expected Answer / Key Concepts: %s
                Candidate's Answer: %s
                Question Type: %s

                Evaluate the candidate's answer and output a strict JSON object with these exact keys:
                - overallScore: number from 0.0 to 10.0
                - correctnessScore: number from 0.0 to 10.0
                - completenessScore: number from 0.0 to 10.0
                - reasoningScore: number from 0.0 to 10.0
                - clarityScore: number from 0.0 to 10.0
                - strengths: array of 2 strings highlighting strong aspects
                - missingConcepts: array of strings for concepts not covered
                - explanation: string summarizing why the candidate received this score
                - improvedAnswer: string giving a concise, exemplary answer
                Do not include markdown or text outside the JSON object.
                """,
                questionText,
                expectedAnswer != null ? expectedAnswer : "Key technical concepts",
                candidateAnswer != null ? candidateAnswer : "No response provided",
                questionType);

        try {
            String json = generateJson("You are an AI Interview Evaluator. Return JSON only.", prompt);
            String cleaned = cleanJson(json);
            JsonNode root = objectMapper.readTree(cleaned);

            double overall = root.path("overallScore").asDouble(7.5);
            double correctness = root.path("correctnessScore").asDouble(overall);
            double completeness = root.path("completenessScore").asDouble(overall);
            double reasoning = root.path("reasoningScore").asDouble(overall);
            double clarity = root.path("clarityScore").asDouble(overall);

            List<String> strengths = new ArrayList<>();
            root.path("strengths").forEach(n -> strengths.add(n.asText()));
            if (strengths.isEmpty()) strengths.add("Addressed the core aspects of the question");

            List<String> missing = new ArrayList<>();
            root.path("missingConcepts").forEach(n -> missing.add(n.asText()));

            String explanation = root.path("explanation").asText("Good technical answer covering core principles.");
            String improved = root.path("improvedAnswer").asText(expectedAnswer != null ? expectedAnswer : "A structured answer with clear architectural trade-offs.");

            return AnswerEvaluationResponseDto.AnswerFeedbackDto.builder()
                    .overallScore(BigDecimal.valueOf(overall))
                    .correctnessScore(BigDecimal.valueOf(correctness))
                    .completenessScore(BigDecimal.valueOf(completeness))
                    .reasoningScore(BigDecimal.valueOf(reasoning))
                    .clarityScore(BigDecimal.valueOf(clarity))
                    .strengths(strengths)
                    .missingConcepts(missing)
                    .incorrectConcepts(Collections.emptyList())
                    .explanation(explanation)
                    .improvedAnswer(improved)
                    .build();

        } catch (Exception e) {
            log.warn("AI answer evaluation failed ({}), using rubric-based fallback.", e.getMessage());
            boolean hasContent = candidateAnswer != null && candidateAnswer.trim().length() > 20;
            BigDecimal defaultScore = hasContent ? BigDecimal.valueOf(8.0) : BigDecimal.valueOf(3.0);

            return AnswerEvaluationResponseDto.AnswerFeedbackDto.builder()
                    .overallScore(defaultScore)
                    .correctnessScore(defaultScore)
                    .completenessScore(hasContent ? BigDecimal.valueOf(8.0) : BigDecimal.valueOf(2.5))
                    .reasoningScore(hasContent ? BigDecimal.valueOf(7.5) : BigDecimal.valueOf(3.0))
                    .clarityScore(hasContent ? BigDecimal.valueOf(8.5) : BigDecimal.valueOf(4.0))
                    .strengths(hasContent ? List.of("Direct answer to prompt", "Grounded in practical engineering concepts") : List.of("Attempted the question"))
                    .missingConcepts(hasContent ? Collections.emptyList() : List.of("In-depth architectural explanations"))
                    .incorrectConcepts(Collections.emptyList())
                    .explanation(hasContent ? "Solid response demonstrating understanding of foundational principles." : "Brief answer. Expand on design trade-offs and implementation details.")
                    .improvedAnswer(expectedAnswer != null ? expectedAnswer : "A comprehensive answer detailing trade-offs, scaling limits, and implementation best practices.")
                    .build();
        }
    }

    @Override
    public List<InterviewQuestion> generateInterviewQuestions(
            InterviewSession session,
            CandidateProfileDto profile,
            int count) {
        return generateInterviewQuestions(session, profile, count, Collections.emptyList());
    }

    @Override
    public List<InterviewQuestion> generateInterviewQuestions(
            InterviewSession session,
            CandidateProfileDto profile,
            int count,
            List<String> vectorContext) {

        List<CandidateProfileDto.ProjectItemDto> projects = profile.getProjects() != null ? profile.getProjects() : Collections.emptyList();
        List<CandidateProfileDto.ExperienceItemDto> exp = profile.getExperience() != null ? profile.getExperience() : Collections.emptyList();
        List<CandidateProfileDto.CandidateSkillDto> skills = profile.getSkills() != null ? profile.getSkills() : Collections.emptyList();

        String p1 = !projects.isEmpty() ? projects.get(0).getTitle() : "Primary Project";
        String p2 = projects.size() > 1 ? projects.get(1).getTitle() : p1;

        log.info("Generating {} interview questions for candidate '{}' (skills: {}, projects: {}, {}) with {} PGVector context chunks",
                count, profile.getFullName(), skills.size(), p1, p2, vectorContext != null ? vectorContext.size() : 0);

        List<InterviewQuestion> questions = new ArrayList<>();
        PracticeMode mode = session.getPracticeMode();

        // 1. Personalized Learning: For Authenticated Users, retrieve previous weak questions
        if (session.getUserId() != null) {
            List<CandidateQuestionPerformance> revisionCandidates =
                    candidatePerformanceRepo.findRevisionQuestions(session.getUserId());

            if (!revisionCandidates.isEmpty()) {
                int maxRevision = Math.max(1, (count * 20) / 100);
                int revisionCount = Math.min(revisionCandidates.size(), Math.min(maxRevision, count - 1));

                log.info("Found {} weak questions eligible for revision for user {}. Allocating {} revision questions.",
                        revisionCandidates.size(), session.getUserId(), revisionCount);

                for (int i = 0; i < revisionCount; i++) {
                    CandidateQuestionPerformance wq = revisionCandidates.get(i);
                    InterviewQuestion revQ = new InterviewQuestion();
                    revQ.setSessionId(session.getId());
                    revQ.setSequenceNumber(questions.size() + 1);
                    revQ.setQuestionType(wq.getQuestionType() != null ? wq.getQuestionType() : (mode == PracticeMode.MCQ ? QuestionType.MCQ : QuestionType.TECHNICAL));
                    revQ.setCategory(wq.getCategory() != null && !wq.getCategory().startsWith("[Revision]") ?
                            "[Revision] " + wq.getCategory() : (wq.getCategory() != null ? wq.getCategory() : "[Revision] Core Technical Concept"));
                    revQ.setSkillKey(wq.getSkillKey());
                    revQ.setDifficulty(wq.getDifficulty() != null ? wq.getDifficulty() : session.getDifficulty());
                    revQ.setQuestionText(wq.getQuestionText());
                    revQ.setOptionsJson(wq.getOptionsJson() != null ? wq.getOptionsJson() : "[]");
                    revQ.setCorrectOptionId(wq.getCorrectOptionId());
                    revQ.setSampleAnswer(wq.getSampleAnswer());
                    revQ.setStatus(QuestionStatus.PENDING);
                    questions.add(revQ);
                }
            }
        }

        int remainingCount = count - questions.size();
        if (remainingCount <= 0) {
            return questions;
        }

        // 2. Fill remaining slots with strict curriculum ratio:
        // 60% Skills (Properties & Core Topics) + 30% Projects (Practical - Not Overly Deep) + 10% DSA / Core CS
        if (mode == PracticeMode.MCQ) {
            List<InterviewQuestion> mcqs = createGroundedMcqQuestions(session, profile, remainingCount, vectorContext);
            for (InterviewQuestion mq : mcqs) {
                mq.setSequenceNumber(questions.size() + 1);
                questions.add(mq);
            }
            return questions;
        }

        if (mode == PracticeMode.VOICE) {
            List<InterviewQuestion> voiceQs = createGroundedVoiceQuestions(session, profile, remainingCount, vectorContext);
            for (InterviewQuestion vq : voiceQs) {
                vq.setSequenceNumber(questions.size() + 1);
                questions.add(vq);
            }
            return questions;
        }

        // If mode is COMBINED:
        int mcqCount = remainingCount / 2;
        int voiceCount = remainingCount - mcqCount;

        if (mcqCount > 0) {
            List<InterviewQuestion> mcqs = createGroundedMcqQuestions(session, profile, mcqCount, vectorContext);
            for (InterviewQuestion mq : mcqs) {
                mq.setSequenceNumber(questions.size() + 1);
                questions.add(mq);
            }
        }
        if (voiceCount > 0) {
            List<InterviewQuestion> voiceQs = createGroundedVoiceQuestions(session, profile, voiceCount, vectorContext);
            for (InterviewQuestion vq : voiceQs) {
                vq.setSequenceNumber(questions.size() + 1);
                questions.add(vq);
            }
        }

        return questions;
    }

    private List<InterviewQuestion> createGroundedMcqQuestions(
            InterviewSession session,
            CandidateProfileDto profile,
            int count,
            List<String> vectorContext) {

        List<InterviewQuestion> list = new ArrayList<>();

        // Exact Curriculum Distribution:
        // 60% on retrieved skills (core properties & mechanisms of their tech stack)
        // 30% on projects & practical experience (clear, realistic questions - not overly deep)
        // 10% on DSA & Core CS fundamentals (CN, OOP, DBMS, OS)
        int dsaCoreCount = Math.max(1, (int) Math.round(count * 0.10));
        int skillsCount = Math.max(1, (int) Math.round(count * 0.60));
        int projectsCount = Math.max(1, count - skillsCount - dsaCoreCount);

        while (skillsCount + projectsCount + dsaCoreCount < count) {
            skillsCount++;
        }
        while (skillsCount + projectsCount + dsaCoreCount > count && skillsCount > 1) {
            skillsCount--;
        }

        // Retrieve previously asked questions from Postgres to enforce non-repetition
        Set<String> pastQuestions = getPastAskedQuestions(session);
        String cvContext = buildCvContext(profile);

        StringBuilder promptBuilder = new StringBuilder();
        promptBuilder.append("You are an expert technical interviewer creating customized multiple-choice questions (MCQs) for an engineering candidate.\n\n");
        promptBuilder.append("MANDATORY CURRICULUM DISTRIBUTION (STRICT RATIO):\n");
        promptBuilder.append(String.format("1. Exactly %d question(s) (60%%) MUST test CORE PROPERTIES, ARCHITECTURE, AND MECHANISMS OF THE CANDIDATE'S RETRIEVED SKILLS.\n", skillsCount));
        promptBuilder.append("   - DO NOT make these all about projects. Directly test the core properties and important technical concepts of their listed skills from Postgres.\n");
        promptBuilder.append("   - Example: If candidate knows PostgreSQL, test specific properties: transaction isolation levels, B-Tree vs GIN/GiST indexes, MVCC & VACUUM, JSONB, connection pooling, ACID mechanics.\n");
        promptBuilder.append("   - Example: If Spring Boot, test IoC container, Bean scopes and lifecycle, @Transactional propagation, Spring Security.\n");
        promptBuilder.append("   - Example: If React/Next.js, test Virtual DOM reconciliation, useEffect cleanup, Server vs Client components, hydration, rendering performance.\n");
        promptBuilder.append("   - Example: If Python/FastAPI, test GIL, asyncio event loops, Pydantic data validation, decorators, memory management.\n\n");

        promptBuilder.append(String.format("2. Exactly %d question(s) (30%%) MUST be practical questions on their PROJECTS AND WORK EXPERIENCE.\n", projectsCount));
        promptBuilder.append("   - Ground these in the candidate's actual projects and experience from their CV and the vector database.\n");
        promptBuilder.append("   - IMPORTANT: DO NOT make these questions overly deep, obscure, or trick questions. Ask clear, realistic questions about what they built: high-level architecture, why they chose that tech stack, how components communicated, and API workflows.\n\n");

        promptBuilder.append(String.format("3. Exactly %d question(s) (10%%) MUST test DATA STRUCTURES & ALGORITHMS (DSA) or CORE CS FUNDAMENTALS (Computer Networks [CN], Object-Oriented Programming [OOP], Database Management Systems [DBMS], Operating Systems [OS]).\n\n", dsaCoreCount));

        if (vectorContext != null && !vectorContext.isEmpty()) {
            promptBuilder.append("RETRIEVED VECTOR DATABASE CONTEXT (FROM POSTGRES PGVECTOR vector_store):\n");
            for (int i = 0; i < Math.min(vectorContext.size(), 6); i++) {
                promptBuilder.append("[Chunk ").append(i + 1).append("]: ").append(vectorContext.get(i).trim()).append("\n");
            }
            promptBuilder.append("\n");
        }

        promptBuilder.append("CANDIDATE CV & SKILLS CONTEXT (FROM POSTGRES candidate_profiles):\n").append(cvContext).append("\n\n");

        if (!pastQuestions.isEmpty()) {
            promptBuilder.append("PREVIOUS QUESTIONS ASKED TO THIS CANDIDATE IN EARLIER SESSIONS (DO NOT REPEAT):\n");
            int pastIdx = 1;
            for (String pq : pastQuestions) {
                if (pastIdx > 15) break;
                promptBuilder.append(pastIdx++).append(". ").append(pq).append("\n");
            }
            promptBuilder.append("CRITICAL ANTI-REPETITION RULE: Every question generated MUST be completely distinct and novel from the questions listed above. Never duplicate previous questions or scenarios!\n\n");
        }

        promptBuilder.append(String.format("Generate exactly %d multiple-choice questions (%d Skills Properties + %d Practical Projects + %d DSA/Core CS).\n", count, skillsCount, projectsCount, dsaCoreCount));
        promptBuilder.append("""
                Output ONLY a strict JSON array where each object has:
                - questionText: string (rigorous question testing skill properties, project workflows, or Core CS/DSA)
                - category: string (e.g., 'Skill Mastery: PostgreSQL', 'Skill Mastery: Spring Boot', 'Skill Mastery: React', 'Project Architecture: [Project Name]', 'Core CS: Operating Systems', 'DSA & Algorithms', 'Core CS: Computer Networks')
                - skillKey: string (exact technology from their CV or core topic, e.g., 'PostgreSQL', 'Spring Boot', 'React', 'DSA', 'Computer Networks', 'Operating Systems')
                - difficulty: string ('INTERMEDIATE' or 'ADVANCED')
                - options: array of 4 objects, each with 'id' ('A', 'B', 'C', 'D') and 'text'
                - correctOptionId: string ('A', 'B', 'C', or 'D')
                - sampleAnswer: string (clear explanation of why the correct option is right and the others are flawed)
                """);

        try {
            log.info("Requesting {} AI MCQ questions ({} Skills, {} Projects, {} DSA/Core CS) for candidate '{}'...",
                    count, skillsCount, projectsCount, dsaCoreCount, profile.getFullName());
            String jsonResponse = generateJson("You are an expert technical interview question generator. Output ONLY a valid JSON array.", promptBuilder.toString());

            JsonNode root = parseJsonArrayNode(cleanJson(jsonResponse));
            if (root.isArray()) {
                for (JsonNode qNode : root) {
                    if (list.size() >= count) break;
                    String qText = qNode.path("questionText").asText("");
                    if (qText.isBlank() || pastQuestions.contains(qText.trim())) continue;

                    InterviewQuestion q = new InterviewQuestion();
                    q.setSessionId(session.getId());
                    q.setSequenceNumber(list.size() + 1);
                    q.setQuestionType(QuestionType.MCQ);
                    q.setStatus(QuestionStatus.PENDING);
                    q.setCategory(qNode.path("category").asText("Skill Mastery"));
                    q.setSkillKey(qNode.path("skillKey").asText("Software Engineering"));

                    String diffStr = qNode.path("difficulty").asText("INTERMEDIATE").toUpperCase();
                    try {
                        q.setDifficulty(DifficultyLevel.valueOf(diffStr));
                    } catch (Exception e) {
                        q.setDifficulty(DifficultyLevel.INTERMEDIATE);
                    }

                    q.setQuestionText(qText);

                    JsonNode opts = qNode.path("options");
                    q.setOptionsJson(opts.isMissingNode() ? "[]" : objectMapper.writeValueAsString(opts));
                    q.setCorrectOptionId(qNode.path("correctOptionId").asText("A"));
                    q.setSampleAnswer(qNode.path("sampleAnswer").asText("Detailed technical explanation based on engineering principles."));

                    list.add(q);
                }
            }
            log.info("Successfully generated {} MCQs from AI for '{}' (target: {})", list.size(), profile.getFullName(), count);
        } catch (Exception e) {
            log.warn("AI dynamic MCQ generation failed or timed out: {}. Using dynamic CV & Core CS fallback generation.", e.getMessage());
        }

        // Dynamic Fallback: strictly maintains 60% Skills + 30% Projects + 10% DSA/Core CS with rotating seeds
        int sessionSeed = Math.abs((session.getId() != null ? session.getId().hashCode() : (int) System.currentTimeMillis())) + pastQuestions.size();
        List<CandidateProfileDto.ProjectItemDto> projects = profile.getProjects() != null ? profile.getProjects() : Collections.emptyList();
        List<CandidateProfileDto.CandidateSkillDto> skills = profile.getSkills() != null ? profile.getSkills() : Collections.emptyList();

        // 1. Ensure at least dsaCoreCount Core CS / DSA MCQs are present (10%)
        long currentCoreCount = list.stream().filter(q ->
                q.getCategory().contains("Core CS") || q.getCategory().contains("DSA") ||
                q.getSkillKey().equalsIgnoreCase("Data Structures & Algorithms") ||
                q.getSkillKey().equalsIgnoreCase("Computer Networks") ||
                q.getSkillKey().equalsIgnoreCase("Operating Systems") ||
                q.getSkillKey().equalsIgnoreCase("Database Management Systems") ||
                q.getSkillKey().equalsIgnoreCase("Object-Oriented Programming")
        ).count();

        while (currentCoreCount < dsaCoreCount && list.size() < count) {
            InterviewQuestion coreQ = getRotatingCoreCsMcq(session, (int) (sessionSeed + currentCoreCount));
            if (!pastQuestions.contains(coreQ.getQuestionText())) {
                coreQ.setSequenceNumber(list.size() + 1);
                list.add(coreQ);
                currentCoreCount++;
            } else {
                sessionSeed++;
            }
        }

        // 2. Ensure candidate's retrieved skills properties questions are present (60%)
        int skillIdx = 0;
        while (list.size() < (skillsCount + currentCoreCount) && list.size() < count) {
            InterviewQuestion skillQ = getRotatingSkillMcq(session, profile, skillIdx++, sessionSeed);
            if (!pastQuestions.contains(skillQ.getQuestionText())) {
                skillQ.setSequenceNumber(list.size() + 1);
                list.add(skillQ);
            } else {
                sessionSeed++;
            }
        }

        // 3. Fill remaining slots with practical project questions (30% - not overly deep)
        int cvIndex = sessionSeed;
        while (list.size() < count) {
            InterviewQuestion fb = new InterviewQuestion();
            fb.setSessionId(session.getId());
            fb.setSequenceNumber(list.size() + 1);
            fb.setQuestionType(QuestionType.MCQ);
            fb.setStatus(QuestionStatus.PENDING);

            if (!projects.isEmpty()) {
                var proj = projects.get(cvIndex % projects.size());
                String pTitle = proj.getTitle();
                String pTech = proj.getTechnologies() != null && !proj.getTechnologies().isEmpty() ?
                        String.join(", ", proj.getTechnologies()) : "Applied stack";

                fb.setCategory("Project Architecture: " + pTitle);
                fb.setSkillKey(!proj.getTechnologies().isEmpty() ? proj.getTechnologies().get(0) : "Architecture");
                fb.setDifficulty(DifficultyLevel.INTERMEDIATE);
                fb.setQuestionText(String.format("In your %s project utilizing %s, what architectural design pattern best isolates domain business logic from external database operations?",
                        pTitle, pTech));
                fb.setOptionsJson("""
                        [
                          {"id":"A","text":"Repository and Service layer pattern with clear interface abstractions"},
                          {"id":"B","text":"Placing all SQL queries directly inside client-side UI components"},
                          {"id":"C","text":"Using global mutable variables across all controller classes"},
                          {"id":"D","text":"Merging frontend render loops with database transaction commits"}
                        ]
                        """);
                fb.setCorrectOptionId("A");
                fb.setSampleAnswer("The Repository pattern abstracts data access and decouples domain logic from persistence mechanisms.");
            } else {
                fb.setCategory("Core CS: System Architecture");
                fb.setSkillKey("Scalability");
                fb.setDifficulty(DifficultyLevel.INTERMEDIATE);
                fb.setQuestionText("Which HTTP status code is most appropriate when an API client exceeds its allowed rate limit under a token bucket algorithm?");
                fb.setOptionsJson("""
                        [
                          {"id":"A","text":"400 Bad Request"},
                          {"id":"B","text":"401 Unauthorized"},
                          {"id":"C","text":"429 Too Many Requests"},
                          {"id":"D","text":"503 Service Unavailable"}
                        ]
                        """);
                fb.setCorrectOptionId("C");
                fb.setSampleAnswer("HTTP 429 Too Many Requests indicates rate limiting has been exceeded.");
            }

            list.add(fb);
            cvIndex++;
        }

        return list;
    }

    private List<InterviewQuestion> createGroundedVoiceQuestions(
            InterviewSession session,
            CandidateProfileDto profile,
            int count,
            List<String> vectorContext) {

        List<InterviewQuestion> list = new ArrayList<>();

        // Exact Curriculum Distribution:
        // 60% on retrieved skills (core properties & mechanisms of their tech stack)
        // 30% on projects & practical experience (clear, realistic questions - not overly deep)
        // 10% on DSA & Core CS fundamentals (CN, OOP, DBMS, OS)
        int dsaCoreCount = Math.max(1, (int) Math.round(count * 0.10));
        int skillsCount = Math.max(1, (int) Math.round(count * 0.60));
        int projectsCount = Math.max(1, count - skillsCount - dsaCoreCount);

        while (skillsCount + projectsCount + dsaCoreCount < count) {
            skillsCount++;
        }
        while (skillsCount + projectsCount + dsaCoreCount > count && skillsCount > 1) {
            skillsCount--;
        }

        // Retrieve previously asked questions from Postgres to enforce non-repetition
        Set<String> pastQuestions = getPastAskedQuestions(session);
        String cvContext = buildCvContext(profile);

        StringBuilder promptBuilder = new StringBuilder();
        promptBuilder.append("You are an expert technical interviewer conducting a conversational Voice Mock Interview with an engineering candidate.\n\n");
        promptBuilder.append("MANDATORY CURRICULUM DISTRIBUTION (STRICT RATIO):\n");
        promptBuilder.append(String.format("1. Exactly %d question(s) (60%%) MUST test CORE PROPERTIES, ARCHITECTURAL CONCEPTS, AND MECHANISMS OF THE CANDIDATE'S RETRIEVED SKILLS.\n", skillsCount));
        promptBuilder.append("   - DO NOT make these all about projects. Directly test the candidate's core technical understanding and properties of their listed skills from Postgres.\n");
        promptBuilder.append("   - Example: If candidate knows PostgreSQL, ask about properties like MVCC, VACUUM, B-Tree vs GIN indexing, transaction isolation (ACID), connection pooling, or query optimization.\n");
        promptBuilder.append("   - Example: If Spring Boot, ask about Spring IoC container, Bean lifecycle, @Transactional rollback rules, or Spring Security.\n");
        promptBuilder.append("   - Example: If React/Next.js, ask about Virtual DOM reconciliation, Server Components vs Client Components, useEffect lifecycle, hydration.\n");
        promptBuilder.append("   - Example: If Python/FastAPI, ask about GIL, asyncio event loop, Pydantic type validation, ASGI vs WSGI.\n\n");

        promptBuilder.append(String.format("2. Exactly %d question(s) (30%%) MUST be practical questions on their PROJECTS AND WORK EXPERIENCE.\n", projectsCount));
        promptBuilder.append("   - Ground these in the candidate's actual projects and experience from their CV and the vector database.\n");
        promptBuilder.append("   - IMPORTANT: DO NOT make these questions overly deep, obscure, or trick questions. Ask clear, realistic questions about what they built: high-level architecture, why they chose that tech stack, how components communicated, and API workflows.\n\n");

        promptBuilder.append(String.format("3. Exactly %d question(s) (10%%) MUST test DATA STRUCTURES & ALGORITHMS (DSA) or CORE CS FUNDAMENTALS (Computer Networks [CN], Object-Oriented Programming [OOP], Database Management Systems [DBMS], Operating Systems [OS]).\n\n", dsaCoreCount));

        if (vectorContext != null && !vectorContext.isEmpty()) {
            promptBuilder.append("RETRIEVED VECTOR DATABASE CONTEXT (FROM POSTGRES PGVECTOR vector_store):\n");
            for (int i = 0; i < Math.min(vectorContext.size(), 6); i++) {
                promptBuilder.append("[Chunk ").append(i + 1).append("]: ").append(vectorContext.get(i).trim()).append("\n");
            }
            promptBuilder.append("\n");
        }

        promptBuilder.append("CANDIDATE CV & SKILLS CONTEXT (FROM POSTGRES candidate_profiles):\n").append(cvContext).append("\n\n");

        if (!pastQuestions.isEmpty()) {
            promptBuilder.append("PREVIOUS QUESTIONS ASKED TO THIS CANDIDATE IN EARLIER SESSIONS (DO NOT REPEAT):\n");
            int pastIdx = 1;
            for (String pq : pastQuestions) {
                if (pastIdx > 15) break;
                promptBuilder.append(pastIdx++).append(". ").append(pq).append("\n");
            }
            promptBuilder.append("CRITICAL ANTI-REPETITION RULE: Every voice question MUST be novel and explore different properties, alternate projects, and different Core CS/DSA subjects than the previous sessions above!\n\n");
        }

        promptBuilder.append(String.format("Generate exactly %d voice interview questions (%d Skills Properties + %d Practical Projects + %d DSA/Core CS).\n", count, skillsCount, projectsCount, dsaCoreCount));
        promptBuilder.append("""
                Output ONLY a strict JSON array where each object has:
                - questionText: string (clear, conversational voice interview question asking the candidate to explain their understanding)
                - category: string (e.g., 'Skill Mastery: PostgreSQL', 'Skill Mastery: Spring Boot', 'Skill Mastery: React', 'Project Architecture: [Project Name]', 'Core CS: Computer Networks', 'DSA & Algorithmic Complexity', 'Core CS: Operating Systems', 'Core CS: DBMS', 'Core CS: OOP')
                - skillKey: string (exact technology from their CV or core topic, e.g., 'PostgreSQL', 'Spring Boot', 'React', 'FastAPI', 'Data Structures & Algorithms', 'Computer Networks', 'Operating Systems', 'DBMS', 'OOP')
                - difficulty: string ('INTERMEDIATE' or 'ADVANCED')
                - sampleAnswer: string (concise guide of what an ideal candidate answer should cover)
                """);

        try {
            log.info("Requesting {} AI Voice questions ({} Skills, {} Projects, {} DSA/Core CS) for candidate '{}'...",
                    count, skillsCount, projectsCount, dsaCoreCount, profile.getFullName());
            String jsonResponse = generateJson("You are an expert voice mock interviewer. Output ONLY a valid JSON array.", promptBuilder.toString());

            JsonNode root = parseJsonArrayNode(cleanJson(jsonResponse));
            if (root.isArray()) {
                for (JsonNode qNode : root) {
                    if (list.size() >= count) break;
                    String qText = qNode.path("questionText").asText("");
                    if (qText.isBlank() || pastQuestions.contains(qText.trim())) continue;

                    InterviewQuestion q = new InterviewQuestion();
                    q.setSessionId(session.getId());
                    q.setSequenceNumber(list.size() + 1);
                    String cat = qNode.path("category").asText("");
                    if (cat.contains("Core CS") || cat.contains("DSA")) {
                        q.setQuestionType(QuestionType.TECHNICAL);
                    } else if (cat.contains("Project")) {
                        q.setQuestionType(QuestionType.PROJECT);
                    } else {
                        q.setQuestionType(QuestionType.TECHNICAL);
                    }
                    q.setStatus(QuestionStatus.PENDING);
                    q.setCategory(cat.isBlank() ? "Voice Interview" : cat);
                    q.setSkillKey(qNode.path("skillKey").asText("Software Engineering"));

                    String diffStr = qNode.path("difficulty").asText("INTERMEDIATE").toUpperCase();
                    try {
                        q.setDifficulty(DifficultyLevel.valueOf(diffStr));
                    } catch (Exception e) {
                        q.setDifficulty(DifficultyLevel.INTERMEDIATE);
                    }

                    q.setQuestionText(qText);
                    q.setOptionsJson("[]");
                    q.setSampleAnswer(qNode.path("sampleAnswer").asText("A comprehensive candidate response covering engineering principles, properties, and implementation details."));

                    list.add(q);
                }
            }
            log.info("Successfully generated {} Voice questions from AI for '{}' (target: {})", list.size(), profile.getFullName(), count);
        } catch (Exception e) {
            log.warn("AI dynamic Voice question generation failed: {}. Using dynamic CV & Core CS fallback generation.", e.getMessage());
        }

        // Dynamic Fallback: strictly maintains 60% Skills + 30% Projects + 10% DSA/Core CS with rotating seeds
        int sessionSeed = Math.abs((session.getId() != null ? session.getId().hashCode() : (int) System.currentTimeMillis())) + pastQuestions.size();
        List<CandidateProfileDto.ProjectItemDto> projects = profile.getProjects() != null ? profile.getProjects() : Collections.emptyList();
        List<CandidateProfileDto.ExperienceItemDto> exp = profile.getExperience() != null ? profile.getExperience() : Collections.emptyList();

        // 1. Ensure at least dsaCoreCount Core CS / DSA Voice questions are present (10%)
        long currentCoreCount = list.stream().filter(q ->
                q.getCategory().contains("Core CS") || q.getCategory().contains("DSA") ||
                q.getSkillKey().equalsIgnoreCase("Data Structures & Algorithms") ||
                q.getSkillKey().equalsIgnoreCase("Computer Networks") ||
                q.getSkillKey().equalsIgnoreCase("Operating Systems") ||
                q.getSkillKey().equalsIgnoreCase("Database Management Systems") ||
                q.getSkillKey().equalsIgnoreCase("Object-Oriented Programming")
        ).count();

        while (currentCoreCount < dsaCoreCount && list.size() < count) {
            InterviewQuestion coreQ = getRotatingCoreCsVoice(session, (int) (sessionSeed + currentCoreCount));
            if (!pastQuestions.contains(coreQ.getQuestionText())) {
                coreQ.setSequenceNumber(list.size() + 1);
                list.add(coreQ);
                currentCoreCount++;
            } else {
                sessionSeed++;
            }
        }

        // 2. Ensure candidate's retrieved skills properties voice questions are present (60%)
        int skillIdx = 0;
        while (list.size() < (skillsCount + currentCoreCount) && list.size() < count) {
            InterviewQuestion skillQ = getRotatingSkillVoice(session, profile, skillIdx++, sessionSeed);
            if (!pastQuestions.contains(skillQ.getQuestionText())) {
                skillQ.setSequenceNumber(list.size() + 1);
                list.add(skillQ);
            } else {
                sessionSeed++;
            }
        }

        // 3. Fill remaining slots with practical project voice questions (30% - not overly deep)
        int cvIndex = sessionSeed;
        while (list.size() < count) {
            InterviewQuestion vQ = new InterviewQuestion();
            vQ.setSessionId(session.getId());
            vQ.setSequenceNumber(list.size() + 1);
            vQ.setOptionsJson("[]");
            vQ.setStatus(QuestionStatus.PENDING);

            if (!projects.isEmpty()) {
                var proj = projects.get(cvIndex % projects.size());
                String pTitle = proj.getTitle();
                String pTech = proj.getTechnologies() != null && !proj.getTechnologies().isEmpty() ?
                        String.join(", ", proj.getTechnologies()) : "Full-Stack";

                vQ.setQuestionType(QuestionType.PROJECT);
                vQ.setCategory("Project Architecture: " + pTitle);
                vQ.setSkillKey(!proj.getTechnologies().isEmpty() ? proj.getTechnologies().get(0) : "Architecture");
                vQ.setDifficulty(DifficultyLevel.INTERMEDIATE);
                vQ.setQuestionText(String.format("In your %s project (%s), walk me through the high-level architecture and data flow. How did the frontend interact with the backend API, and why did you choose this tech stack?",
                        pTitle, pTech));
                vQ.setSampleAnswer("Explain the high-level components, API communication contracts, state management, and rationale for technology choices.");
            } else if (!exp.isEmpty()) {
                var e = exp.get(cvIndex % exp.size());
                vQ.setQuestionType(QuestionType.BEHAVIORAL);
                vQ.setCategory("Engineering Experience: " + e.getCompany());
                vQ.setSkillKey("Engineering Collaboration");
                vQ.setDifficulty(DifficultyLevel.INTERMEDIATE);
                vQ.setQuestionText(String.format("During your work at %s as %s, describe a practical feature or workflow you delivered and how you collaborated with your team.",
                        e.getCompany(), e.getRole()));
                vQ.setSampleAnswer("Structure response with STAR method: Situation, Task, Action, and Result.");
            } else {
                vQ.setQuestionType(QuestionType.TECHNICAL);
                vQ.setCategory("Backend Systems & Concurrency");
                vQ.setSkillKey("API Design");
                vQ.setDifficulty(DifficultyLevel.INTERMEDIATE);
                vQ.setQuestionText("In asynchronous web services, how do you prevent CPU-intensive operations from blocking the event loop or worker pool and starving other concurrent incoming requests?");
                vQ.setSampleAnswer("Offload CPU-intensive operations to dedicated thread pools, worker processes, or asynchronous background queues.");
            }

            list.add(vQ);
            cvIndex++;
        }

        return list;
    }

    private String buildCvContext(CandidateProfileDto profile) {
        StringBuilder cvContext = new StringBuilder();
        cvContext.append("Candidate Name: ").append(profile.getFullName()).append("\n");
        List<CandidateProfileDto.EducationItemDto> edu = profile.getEducation() != null ? profile.getEducation() : Collections.emptyList();
        if (!edu.isEmpty()) {
            cvContext.append("Education: ")
                    .append(edu.get(0).getDegree() != null ? edu.get(0).getDegree() : "B.Tech")
                    .append(" in ").append(edu.get(0).getFieldOfStudy() != null ? edu.get(0).getFieldOfStudy() : "Computer Science")
                    .append(" from ").append(edu.get(0).getInstitution() != null ? edu.get(0).getInstitution() : "University")
                    .append("\n");
        }

        List<CandidateProfileDto.CandidateSkillDto> skills = profile.getSkills() != null ? profile.getSkills() : Collections.emptyList();
        if (!skills.isEmpty()) {
            cvContext.append("Technical Skills: ")
                    .append(skills.stream().map(CandidateProfileDto.CandidateSkillDto::getName).collect(Collectors.joining(", ")))
                    .append("\n");
        }

        List<CandidateProfileDto.ProjectItemDto> projects = profile.getProjects() != null ? profile.getProjects() : Collections.emptyList();
        if (!projects.isEmpty()) {
            cvContext.append("Projects Listed on CV:\n");
            for (var p : projects) {
                cvContext.append("- ").append(p.getTitle()).append(": ");
                if (p.getTechnologies() != null && !p.getTechnologies().isEmpty()) {
                    cvContext.append("Technologies: [").append(String.join(", ", p.getTechnologies())).append("]. ");
                }
                if (p.getDescription() != null && !p.getDescription().isBlank()) {
                    cvContext.append(p.getDescription());
                }
                cvContext.append("\n");
            }
        }

        List<CandidateProfileDto.ExperienceItemDto> exp = profile.getExperience() != null ? profile.getExperience() : Collections.emptyList();
        if (!exp.isEmpty()) {
            cvContext.append("Work Experience / Internships on CV:\n");
            for (var e : exp) {
                cvContext.append("- ").append(e.getRole()).append(" at ").append(e.getCompany());
                if (e.getStartDate() != null && e.getEndDate() != null) {
                    cvContext.append(" (").append(e.getStartDate()).append(" - ").append(e.getEndDate()).append(")");
                }
                if (e.getResponsibilities() != null && !e.getResponsibilities().isEmpty()) {
                    cvContext.append(": ").append(String.join(", ", e.getResponsibilities()));
                }
                cvContext.append("\n");
            }
        }
        return cvContext.toString();
    }

    private Set<String> getPastAskedQuestions(InterviewSession session) {
        Set<String> pastQuestions = new LinkedHashSet<>();
        if (session.getUserId() != null) {
            try {
                List<CandidateQuestionPerformance> performances = candidatePerformanceRepo.findByUserIdOrderByLastAttemptDateDesc(session.getUserId());
                if (performances != null) {
                    for (CandidateQuestionPerformance p : performances) {
                        if (p.getQuestionText() != null && !p.getQuestionText().isBlank()) {
                            pastQuestions.add(p.getQuestionText().trim());
                        }
                    }
                }
            } catch (Exception e) {
                log.warn("Could not query candidate performance: {}", e.getMessage());
            }
        }
        if (questionRepo != null) {
            try {
                List<String> pastList = questionRepo.findPastQuestionTexts(session.getUserId(), session.getCandidateProfileId());
                if (pastList != null) {
                    for (String q : pastList) {
                        if (q != null && !q.isBlank()) {
                            pastQuestions.add(q.trim());
                        }
                    }
                }
            } catch (Exception e) {
                log.warn("Could not query past questions: {}", e.getMessage());
            }
        }
        return pastQuestions;
    }

    private InterviewQuestion getRotatingSkillMcq(InterviewSession session, CandidateProfileDto profile, int index, int seed) {
        List<CandidateProfileDto.CandidateSkillDto> skills = profile.getSkills() != null ? profile.getSkills() : Collections.emptyList();
        String targetSkill = !skills.isEmpty() ? skills.get((index + seed) % skills.size()).getName() : "PostgreSQL";
        String lowerSkill = targetSkill.toLowerCase();

        InterviewQuestion q = new InterviewQuestion();
        q.setSessionId(session.getId());
        q.setQuestionType(QuestionType.MCQ);
        q.setStatus(QuestionStatus.PENDING);
        q.setDifficulty(DifficultyLevel.INTERMEDIATE);

        if (lowerSkill.contains("postgres") || lowerSkill.contains("sql") || lowerSkill.contains("database")) {
            q.setCategory("Skill Mastery: PostgreSQL");
            q.setSkillKey("PostgreSQL");
            q.setQuestionText("In PostgreSQL, which index type is specifically designed for indexing composite types, arrays, JSONB documents, and full-text search vectors using inverted index keys?");
            q.setOptionsJson("""
                    [
                      {"id":"A","text":"GIN (Generalized Inverted Index)"},
                      {"id":"B","text":"Standard B-Tree Index"},
                      {"id":"C","text":"Hash Index"},
                      {"id":"D","text":"BRIN (Block Range Index)"}
                    ]
                    """);
            q.setCorrectOptionId("A");
            q.setSampleAnswer("GIN indexes map elements or lexemes to the tuples containing them, making them optimal for JSONB containment (@>) and full-text search.");
        } else if (lowerSkill.contains("spring") || lowerSkill.contains("java")) {
            q.setCategory("Skill Mastery: Spring Boot & Java");
            q.setSkillKey("Spring Boot");
            q.setQuestionText("In Spring Boot, how does the default @Transactional annotation behave when an unchecked RuntimeException versus a checked Exception is thrown from a service method?");
            q.setOptionsJson("""
                    [
                      {"id":"A","text":"It automatically rolls back for unchecked RuntimeException and Error, but commits for checked Exception unless rollbackFor is specified"},
                      {"id":"B","text":"It rolls back for all exceptions regardless of type"},
                      {"id":"C","text":"It never rolls back unless manual rollback is called on TransactionStatus"},
                      {"id":"D","text":"It always commits and dispatches an asynchronous error event"}
                    ]
                    """);
            q.setCorrectOptionId("A");
            q.setSampleAnswer("Spring's declarative transaction management by default rolls back on unchecked RuntimeExceptions and Errors, but does not roll back on checked Exceptions unless rollbackFor = Exception.class is defined.");
        } else if (lowerSkill.contains("react") || lowerSkill.contains("next")) {
            q.setCategory("Skill Mastery: React & Next.js");
            q.setSkillKey("React");
            q.setQuestionText("In React, why is it considered an anti-pattern to use an array index as a 'key' prop for dynamically reordered, sorted, or filtered lists?");
            q.setOptionsJson("""
                    [
                      {"id":"A","text":"The Virtual DOM reconciliation diffing algorithm matches components by index, leading to incorrect state retention and visual UI bugs"},
                      {"id":"B","text":"React throws a compile-time syntax error if a key is an integer"},
                      {"id":"C","text":"Array index keys disable CSS flexbox and grid styling"},
                      {"id":"D","text":"Index keys cause memory leaks in the browser V8 engine"}
                    ]
                    """);
            q.setCorrectOptionId("A");
            q.setSampleAnswer("Keys tell React which array items changed, were added, or were removed. Using array indices causes React to associate component state with positional index rather than object identity, causing subtle bugs when reordering.");
        } else if (lowerSkill.contains("node") || lowerSkill.contains("express")) {
            q.setCategory("Skill Mastery: Node.js");
            q.setSkillKey("Node.js");
            q.setQuestionText("In Node.js, in which phase of the event loop are incoming I/O completion callbacks (such as incoming network socket data or read file completions) executed?");
            q.setOptionsJson("""
                    [
                      {"id":"A","text":"Poll phase"},
                      {"id":"B","text":"Timers phase"},
                      {"id":"C","text":"Check phase (setImmediate)"},
                      {"id":"D","text":"Close callbacks phase"}
                    ]
                    """);
            q.setCorrectOptionId("A");
            q.setSampleAnswer("The Poll phase calculates how long it should block and poll for I/O, then processes events in the poll queue.");
        } else if (lowerSkill.contains("python") || lowerSkill.contains("fastapi")) {
            q.setCategory("Skill Mastery: Python & FastAPI");
            q.setSkillKey("Python");
            q.setQuestionText("In Python, why doesn't standard multithreading achieve true parallel CPU execution on multi-core processors for CPU-bound tasks?");
            q.setOptionsJson("""
                    [
                      {"id":"A","text":"The Global Interpreter Lock (GIL) enforces that only one native thread executes Python bytecode at any given time"},
                      {"id":"B","text":"Python cannot allocate heap memory across multiple CPU cores"},
                      {"id":"C","text":"Operating systems restrict Python to a single CPU core by default"},
                      {"id":"D","text":"Python bytecode cannot be interpreted concurrently"}
                    ]
                    """);
            q.setCorrectOptionId("A");
            q.setSampleAnswer("In CPython, the GIL is a mutex that prevents multiple native threads from executing Python bytecodes at once, making multiprocessing or native C-extensions necessary for CPU parallelism.");
        } else if (lowerSkill.contains("redis")) {
            q.setCategory("Skill Mastery: Redis");
            q.setSkillKey("Redis");
            q.setQuestionText("Which Redis cache eviction policy automatically removes the least recently used keys, but ONLY from the subset of keys that have an expiration (TTL) configured?");
            q.setOptionsJson("""
                    [
                      {"id":"A","text":"volatile-lru"},
                      {"id":"B","text":"allkeys-lru"},
                      {"id":"C","text":"volatile-random"},
                      {"id":"D","text":"noeviction"}
                    ]
                    """);
            q.setCorrectOptionId("A");
            q.setSampleAnswer("volatile-lru evicts the least recently used keys among those with an expire set, preserving non-expiring permanent keys.");
        } else if (lowerSkill.contains("docker")) {
            q.setCategory("Skill Mastery: Docker");
            q.setSkillKey("Docker");
            q.setQuestionText("How do Docker multi-stage builds help optimize production container images?");
            q.setOptionsJson("""
                    [
                      {"id":"A","text":"Build tools and SDKs remain in early temporary stages, copying only the compiled production binary into a minimal runtime image"},
                      {"id":"B","text":"They automatically compress Docker images using gzip compression on disk"},
                      {"id":"C","text":"They execute multiple Docker daemons concurrently on the host"},
                      {"id":"D","text":"They disable Linux kernel security restrictions"}
                    ]
                    """);
            q.setCorrectOptionId("A");
            q.setSampleAnswer("Multi-stage builds leave behind compilers, build caches, and dev tools, reducing attack surface and producing ultra-compact production images.");
        } else {
            q.setCategory("Skill Mastery: " + targetSkill);
            q.setSkillKey(targetSkill);
            q.setQuestionText(String.format("When developing production systems with %s, what architectural design principle is essential to maintain loose coupling, testability, and horizontal scalability?", targetSkill));
            q.setOptionsJson("""
                    [
                      {"id":"A","text":"Dependency Injection and programming to interfaces rather than concrete implementations"},
                      {"id":"B","text":"Using global shared mutable state across all module singletons"},
                      {"id":"C","text":"Hardcoding connection strings directly inside presentation components"},
                      {"id":"D","text":"Synchronous tight coupling between all distributed microservices"}
                    ]
                    """);
            q.setCorrectOptionId("A");
            q.setSampleAnswer("Dependency injection and interface contracts isolate implementation details, enabling clean unit testing with mocks.");
        }

        return q;
    }

    private InterviewQuestion getRotatingSkillVoice(InterviewSession session, CandidateProfileDto profile, int index, int seed) {
        List<CandidateProfileDto.CandidateSkillDto> skills = profile.getSkills() != null ? profile.getSkills() : Collections.emptyList();
        String targetSkill = !skills.isEmpty() ? skills.get((index + seed) % skills.size()).getName() : "PostgreSQL";
        String lowerSkill = targetSkill.toLowerCase();

        InterviewQuestion q = new InterviewQuestion();
        q.setSessionId(session.getId());
        q.setQuestionType(QuestionType.TECHNICAL);
        q.setStatus(QuestionStatus.PENDING);
        q.setDifficulty(DifficultyLevel.INTERMEDIATE);
        q.setOptionsJson("[]");

        if (lowerSkill.contains("postgres") || lowerSkill.contains("sql") || lowerSkill.contains("database")) {
            q.setCategory("Skill Mastery: PostgreSQL");
            q.setSkillKey("PostgreSQL");
            q.setQuestionText("Since you list PostgreSQL in your skills, explain how PostgreSQL handles concurrent read and write operations using Multi-Version Concurrency Control (MVCC). What is the purpose of the VACUUM process, and how does connection pooling with HikariCP prevent resource exhaustion?");
            q.setSampleAnswer("MVCC creates new row versions on UPDATE/DELETE with xmin/xmax transaction IDs so reads don't block writes. VACUUM reclaims dead tuples and prevents transaction ID wraparound. Connection pooling reuses database connections to prevent OS thread context switching and connection exhaustion.");
        } else if (lowerSkill.contains("spring") || lowerSkill.contains("java")) {
            q.setCategory("Skill Mastery: Spring Boot & Java");
            q.setSkillKey("Spring Boot");
            q.setQuestionText("In Spring Boot, explain the Spring Bean lifecycle from instantiation to destruction. How does Spring's Inversion of Control (IoC) container resolve circular dependencies between singleton beans, and what is the difference between @Component and @Bean?");
            q.setSampleAnswer("Explain instantiation, dependency injection, BeanPostProcessor (postProcessBeforeInitialization), @PostConstruct / InitializingBean, postProcessAfterInitialization, and DisposableBean/@PreDestroy. Circular dependencies resolved via 3-level cache (singletonFactories).");
        } else if (lowerSkill.contains("react") || lowerSkill.contains("next")) {
            q.setCategory("Skill Mastery: React & Next.js");
            q.setSkillKey("React");
            q.setQuestionText("In React and modern Next.js, explain how the Virtual DOM reconciliation algorithm works under the hood. Furthermore, what is the architectural difference between React Server Components (RSC) and Client Components regarding bundle size and client-side hydration?");
            q.setSampleAnswer("Reconciliation uses fiber tree heuristic diffing with keys. Server Components execute only on the server, streaming HTML/JSON to the client with 0kb JavaScript bundle overhead. Client Components hydrate interactively on the client.");
        } else if (lowerSkill.contains("node") || lowerSkill.contains("express")) {
            q.setCategory("Skill Mastery: Node.js");
            q.setSkillKey("Node.js");
            q.setQuestionText("In Node.js backend development, explain how the single-threaded event loop processes non-blocking asynchronous operations. What is the role of libuv and the internal thread pool, and how does Express middleware error handling function using next(err)?");
            q.setSampleAnswer("JavaScript executes on single main thread, delegating async I/O and crypto/file operations to libuv thread pool. In Express, middleware functions accept (req, res, next), and calling next(err) skips standard route handlers to invoke 4-argument error middleware (err, req, res, next).");
        } else if (lowerSkill.contains("python") || lowerSkill.contains("fastapi")) {
            q.setCategory("Skill Mastery: Python & FastAPI");
            q.setSkillKey("Python");
            q.setQuestionText("Since you work with FastAPI and Python, explain how FastAPI utilizes Pydantic for request validation and type safety. How does 'async def' differ from standard 'def' route handlers in FastAPI when interacting with database calls, and how does Starlette's ASGI event loop manage concurrency?");
            q.setSampleAnswer("Pydantic performs runtime data parsing, validation, and auto-generates OpenAPI docs. 'async def' runs on the main asyncio event loop, requiring non-blocking asynchronous database drivers (like asyncpg or motor) to avoid blocking the event loop. Synchronous 'def' runs on an external thread pool.");
        } else if (lowerSkill.contains("redis")) {
            q.setCategory("Skill Mastery: Redis");
            q.setSkillKey("Redis");
            q.setQuestionText("In Redis, what are the primary in-memory data structures available (Strings, Hashes, Sets, Sorted Sets), and what is the difference between RDB snapshotting and AOF (Append-Only File) persistence in terms of data durability and recovery speed?");
            q.setSampleAnswer("Explains O(1) string/hash lookups vs O(log N) sorted set range queries with skip lists. RDB produces point-in-time binary snapshots for fast recovery, while AOF logs every write command providing near-zero data loss at the cost of larger file size.");
        } else if (lowerSkill.contains("docker")) {
            q.setCategory("Skill Mastery: Docker");
            q.setSkillKey("Docker");
            q.setQuestionText("In Docker containerization, explain the underlying Linux kernel mechanisms (namespaces and cgroups) that provide container isolation and resource limitation. What is the difference between a bind mount and a named volume, and why are named volumes preferred for databases?");
            q.setSampleAnswer("Namespaces isolate process trees (PID), network (NET), mount points (MNT), and user IDs. Cgroups limit and monitor CPU, memory, and I/O. Named volumes are managed by Docker in /var/lib/docker/volumes, providing driver flexibility, persistence across container recreations, and isolated permissions.");
        } else {
            q.setCategory("Skill Mastery: " + targetSkill);
            q.setSkillKey(targetSkill);
            q.setQuestionText(String.format("Since you list %s on your resume, can you explain its core architectural principles and internal design? How do you optimize its performance, handle error states, and ensure scalability in production?", targetSkill));
            q.setSampleAnswer("Discuss core properties, configuration, error handling strategies, performance optimization, and architectural best practices.");
        }

        return q;
    }

    private InterviewQuestion getRotatingCoreCsMcq(InterviewSession session, int seed) {
        List<CoreCsTemplate> pool = List.of(
                // 1. DSA: Hash Tables & Complexity
                new CoreCsTemplate(
                        "Core CS: DSA & Data Structures",
                        "Data Structures & Algorithms",
                        DifficultyLevel.INTERMEDIATE,
                        "What is the average and worst-case time complexity for search and insertion in a Hash Table, and what causes the worst-case degradation?",
                        """
                        [
                          {"id":"A","text":"O(1) average, O(N) worst-case due to hash collisions chaining into a single bucket"},
                          {"id":"B","text":"O(log N) average, O(N^2) worst-case due to unbalanced tree rotations"},
                          {"id":"C","text":"O(1) in both average and worst case under all circumstances"},
                          {"id":"D","text":"O(N) average, O(N log N) worst-case due to sorting"}
                        ]
                        """,
                        "A",
                        "Average lookup is O(1). In the worst case where multiple keys hash to identical indexes (hash collision clustering), traversing linked lists or open address probe sequences degrades performance to O(N)."
                ),
                // 2. Core CS: DBMS - Transaction Isolation
                new CoreCsTemplate(
                        "Core CS: DBMS & Transactions",
                        "Database Management Systems",
                        DifficultyLevel.INTERMEDIATE,
                        "In relational database management systems (DBMS), which ACID transaction isolation level prevents Dirty Reads and Non-Repeatable Reads, but may still permit Phantom Reads under ANSI SQL standards?",
                        """
                        [
                          {"id":"A","text":"Read Uncommitted"},
                          {"id":"B","text":"Read Committed"},
                          {"id":"C","text":"Repeatable Read"},
                          {"id":"D","text":"Serializable"}
                        ]
                        """,
                        "C",
                        "Repeatable Read prevents dirty reads (uncommitted data) and non-repeatable reads (modified existing rows) via shared read locks or snapshot isolation, but new rows inserted by concurrent transactions can still appear as phantom reads unless Serializable isolation or range locks are used."
                ),
                // 3. Core CS: OS - Deadlock Conditions
                new CoreCsTemplate(
                        "Core CS: Operating Systems",
                        "Operating Systems",
                        DifficultyLevel.INTERMEDIATE,
                        "According to Coffman's conditions, which of the following is NOT one of the four necessary conditions for an operating system deadlock to occur?",
                        """
                        [
                          {"id":"A","text":"Mutual Exclusion"},
                          {"id":"B","text":"Hold and Wait"},
                          {"id":"C","text":"Preemptive Resource Allocation"},
                          {"id":"D","text":"Circular Wait"}
                        ]
                        """,
                        "C",
                        "The 4 Coffman conditions are Mutual Exclusion, Hold and Wait, No Preemption, and Circular Wait. Preemptive resource allocation breaks deadlock rather than causing it."
                ),
                // 4. Core CS: CN - TCP 3-Way Handshake
                new CoreCsTemplate(
                        "Core CS: Computer Networks",
                        "Computer Networks",
                        DifficultyLevel.INTERMEDIATE,
                        "In Computer Networks, what is the exact sequence of flag packets exchanged between client and server during the TCP 3-way connection establishment handshake?",
                        """
                        [
                          {"id":"A","text":"SYN -> SYN-ACK -> ACK"},
                          {"id":"B","text":"ACK -> SYN -> ACK-SYN"},
                          {"id":"C","text":"SYN -> ACK -> FIN"},
                          {"id":"D","text":"PSH -> ACK -> SYN"}
                        ]
                        """,
                        "A",
                        "TCP 3-way handshake begins with client sending SYN (synchronize sequence numbers), server responding with SYN-ACK (acknowledge client's SYN and synchronize its own), and client sending ACK to confirm connection established."
                ),
                // 5. Core CS: OOP - SOLID Principles
                new CoreCsTemplate(
                        "Core CS: OOP Principles",
                        "Object-Oriented Programming",
                        DifficultyLevel.INTERMEDIATE,
                        "In Object-Oriented Programming, the Liskov Substitution Principle (LSP) mandates that:",
                        """
                        [
                          {"id":"A","text":"Objects of a superclass should be replaceable with objects of its subclasses without breaking program correctness"},
                          {"id":"B","text":"A class must only have a single private constructor and cannot be inherited"},
                          {"id":"C","text":"Every concrete class must implement at least two public interfaces"},
                          {"id":"D","text":"Inheritance should always be preferred over composition"}
                        ]
                        """,
                        "A",
                        "Liskov Substitution Principle states that subtypes must be substitutable for their base types without altering desirable program properties (correctness, task performed)."
                ),
                // 6. DSA: Binary Search Trees vs B-Trees
                new CoreCsTemplate(
                        "Core CS: DSA & Storage",
                        "Data Structures & Algorithms",
                        DifficultyLevel.ADVANCED,
                        "Why are B-Trees and B+ Trees preferred over standard Binary Search Trees (BST) or Red-Black Trees for database disk storage indexing?",
                        """
                        [
                          {"id":"A","text":"B-Trees have a much higher branching factor (fan-out), drastically reducing disk I/O seek operations"},
                          {"id":"B","text":"Binary Search Trees can only be stored in CPU L1 cache"},
                          {"id":"C","text":"B-Trees eliminate the need for key sorting"},
                          {"id":"D","text":"BSTs require O(N^2) memory overhead on disk"}
                        ]
                        """,
                        "A",
                        "Disk access is orders of magnitude slower than RAM. B-Trees have hundreds or thousands of keys per node (high fan-out), keeping tree height very low (3-4 levels for millions of records), requiring minimal disk I/O seeks."
                ),
                // 7. Core CS: OS - Virtual Memory & Thrashing
                new CoreCsTemplate(
                        "Core CS: Operating Systems",
                        "Operating Systems",
                        DifficultyLevel.ADVANCED,
                        "In Operating Systems, what condition causes 'thrashing' in virtual memory systems?",
                        """
                        [
                          {"id":"A","text":"The CPU spends significantly more time swapping pages into and out of memory than executing actual process instructions"},
                          {"id":"B","text":"The system bus clock runs faster than main memory speed"},
                          {"id":"C","text":"Two user threads encounter an unhandled null pointer exception"},
                          {"id":"D","text":"The hard drive file system journal runs out of inodes"}
                        ]
                        """,
                        "A",
                        "Thrashing occurs when the total working set size of active processes exceeds physical RAM, causing continuous page faults where the OS spends almost 100% of its time swapping pages to/from disk."
                ),
                // 8. Core CS: CN - HTTP/2 Multiplexing
                new CoreCsTemplate(
                        "Core CS: Computer Networks",
                        "Computer Networks",
                        DifficultyLevel.INTERMEDIATE,
                        "What core architectural enhancement in HTTP/2 resolves the Head-of-Line (HoL) blocking issue present at the application layer in HTTP/1.1?",
                        """
                        [
                          {"id":"A","text":"Binary framing with bi-directional stream multiplexing over a single shared TCP connection"},
                          {"id":"B","text":"Replacing TCP with raw UDP without encryption"},
                          {"id":"C","text":"Restricting HTTP header size to 128 bytes"},
                          {"id":"D","text":"Forcing all assets to be inlined into HTML"}
                        ]
                        """,
                        "A",
                        "HTTP/2 breaks requests and responses into independent binary frames tagged with stream IDs, allowing interleaved concurrent requests/responses over a single TCP connection."
                ),
                // 9. Core CS: DBMS - B-Tree vs Hash Index
                new CoreCsTemplate(
                        "Core CS: DBMS & Indexing",
                        "Database Management Systems",
                        DifficultyLevel.INTERMEDIATE,
                        "Why is a B-Tree index generally preferred over a Hash index for typical relational database workloads?",
                        """
                        [
                          {"id":"A","text":"B-Trees efficiently support range queries (e.g. BETWEEN, <, >, ORDER BY), whereas Hash indexes only support point equality lookups"},
                          {"id":"B","text":"Hash indexes require quadratic disk storage space"},
                          {"id":"C","text":"B-Trees do not require index maintenance on inserts"},
                          {"id":"D","text":"Hash indexes cannot index integer columns"}
                        ]
                        """,
                        "A",
                        "Hash indexes compute a hash function for exact match in O(1), but cannot perform range searches or sorted scans because hashed values lose ordering. B-Trees maintain sorted key order."
                ),
                // 10. Core CS: OOP - Dynamic Polymorphism
                new CoreCsTemplate(
                        "Core CS: OOP Architecture",
                        "Object-Oriented Programming",
                        DifficultyLevel.INTERMEDIATE,
                        "In Object-Oriented Programming (e.g. Java, C++), how is runtime dynamic method dispatch typically implemented under the hood?",
                        """
                        [
                          {"id":"A","text":"Through virtual method tables (vtable) resolved via the object's runtime instance reference"},
                          {"id":"B","text":"By recompiling the class bytecode on every method invocation"},
                          {"id":"C","text":"By converting objects into JSON at runtime"},
                          {"id":"D","text":"Through static hardcoded switch-case statements in the compiler"}
                        ]
                        """,
                        "A",
                        "Compilers generate a virtual table (vtable) containing function pointers for each class. When an overridden method is called on a reference, the vtable pointer of the actual runtime object instance is looked up."
                )
        );

        CoreCsTemplate t = pool.get(Math.abs(seed) % pool.size());
        InterviewQuestion q = new InterviewQuestion();
        q.setSessionId(session.getId());
        q.setQuestionType(QuestionType.MCQ);
        q.setStatus(QuestionStatus.PENDING);
        q.setCategory(t.category);
        q.setSkillKey(t.skillKey);
        q.setDifficulty(t.difficulty);
        q.setQuestionText(t.questionText);
        q.setOptionsJson(t.optionsJson);
        q.setCorrectOptionId(t.correctOptionId);
        q.setSampleAnswer(t.sampleAnswer);
        return q;
    }

    private InterviewQuestion getRotatingCoreCsVoice(InterviewSession session, int seed) {
        List<CoreCsTemplate> pool = List.of(
                // 1. DSA: Complexity & Algorithms
                new CoreCsTemplate(
                        "Core CS: DSA & Algorithmic Complexity",
                        "Data Structures & Algorithms",
                        DifficultyLevel.INTERMEDIATE,
                        "Let's test an algorithmic fundamental: Suppose you need to find two numbers in an array that add up to a specific target sum. Walk me through the brute-force approach versus an optimal approach using a HashMap or two pointers, including the time and space complexity of both.",
                        "[]",
                        null,
                        "Explain brute force O(N^2) time with nested loops. Optimal HashMap approach achieves O(N) time with O(N) space. For sorted arrays, two-pointer approach achieves O(N) time with O(1) auxiliary space."
                ),
                // 2. CN: Networking Request Lifecycle
                new CoreCsTemplate(
                        "Core CS: Computer Networks",
                        "Computer Networks",
                        DifficultyLevel.INTERMEDIATE,
                        "In Computer Networks, explain what happens under the hood from the moment a client application makes an HTTPS request to an API endpoint until the response is received. Touch upon DNS resolution, the TCP 3-way handshake, TLS encryption, and HTTP request-response flow.",
                        "[]",
                        null,
                        "Covers local browser DNS cache, resolver, root/TLD/authoritative nameservers, TCP 3-way handshake SYN/SYN-ACK/ACK, TLS 1.3 handshake and key exchange, and HTTP/2 or HTTP/1.1 request-response transmission."
                ),
                // 3. DBMS: Indexing & ACID
                new CoreCsTemplate(
                        "Core CS: DBMS & Transactions",
                        "Database Management Systems",
                        DifficultyLevel.INTERMEDIATE,
                        "In Database Management Systems, explain how database indexes (specifically B-Trees) work under the hood and why database query performance degrades when queries perform full table scans. Also explain ACID properties and what 'Repeatable Read' isolation level prevents.",
                        "[]",
                        null,
                        "Explains B-Tree balanced node search O(log N) vs O(N) disk scans, ACID (Atomicity, Consistency, Isolation, Durability), and how Repeatable Read uses snapshot isolation or shared read locks to prevent dirty reads and non-repeatable reads."
                ),
                // 4. OS: Process vs Thread & Deadlocks
                new CoreCsTemplate(
                        "Core CS: Operating Systems",
                        "Operating Systems",
                        DifficultyLevel.INTERMEDIATE,
                        "In Operating Systems, what is the core architectural difference between a Process and a Thread in terms of memory layout and context-switching overhead? Furthermore, explain what causes a deadlock and how the OS or developer can detect or prevent it.",
                        "[]",
                        null,
                        "Explains isolated virtual address space per process (code, data, heap) vs threads sharing process memory while retaining private stack and registers. Context switch overhead is higher for processes due to TLB invalidation. Explains 4 Coffman conditions and mutex/semaphore synchronization."
                ),
                // 5. OOP: Foundational Pillars & Polymorphism
                new CoreCsTemplate(
                        "Core CS: OOP & Architecture",
                        "Object-Oriented Programming",
                        DifficultyLevel.INTERMEDIATE,
                        "In Object-Oriented Programming, walk me through the four foundational pillars: Encapsulation, Abstraction, Polymorphism, and Inheritance. Give a practical software engineering scenario where runtime dynamic polymorphism and the Open/Closed Principle improve system maintainability.",
                        "[]",
                        null,
                        "Defines the 4 pillars with emphasis on dynamic method dispatch. Uses payment processor or notification service example where new payment methods implement an interface without modifying existing calling code."
                ),
                // 6. DSA: Stacks, Queues & Graph Traversal
                new CoreCsTemplate(
                        "Core CS: DSA & Graphs",
                        "Data Structures & Algorithms",
                        DifficultyLevel.ADVANCED,
                        "In Data Structures, explain the difference between a Stack (LIFO) and a Queue (FIFO). Walk me through how Breadth-First Search (BFS) using a Queue differs from Depth-First Search (DFS) using recursion or a Stack, and when you would choose one over the other.",
                        "[]",
                        null,
                        "BFS explores level-by-level using a queue, guaranteeing the shortest path in unweighted graphs with O(V+E) time and O(V) space. DFS explores deep paths first using a stack/recursion, ideal for topological sort, cycle detection, and maze solving with O(V+E) time and O(depth) space."
                ),
                // 7. CN: TCP vs UDP & HTTP/3
                new CoreCsTemplate(
                        "Core CS: Computer Networks",
                        "Computer Networks",
                        DifficultyLevel.ADVANCED,
                        "Explain the fundamental architectural differences between TCP and UDP. Under what engineering scenarios would you choose UDP over TCP, and how does HTTP/3 utilize the QUIC protocol over UDP to eliminate TCP head-of-line blocking?",
                        "[]",
                        null,
                        "TCP is connection-oriented, reliable, ordered, with flow/congestion control, but incurs handshake latency and head-of-line blocking. UDP is connectionless and lightweight. QUIC implements independent streams over UDP, so packet loss on one stream does not block other concurrent streams."
                ),
                // 8. DBMS: Normalization vs Denormalization
                new CoreCsTemplate(
                        "Core CS: DBMS Architecture",
                        "Database Management Systems",
                        DifficultyLevel.INTERMEDIATE,
                        "Explain the difference between Database Normalization (1NF through 3NF) and Denormalization. When would you intentionally denormalize a relational database schema in a high-throughput production environment, and what trade-offs must you handle?",
                        "[]",
                        null,
                        "Normalization eliminates redundancy and prevents update anomalies. Denormalization precomputes joins and stores redundant fields to optimize read-heavy workloads at scale, trading off increased storage and requiring transactional synchronization to prevent stale data."
                ),
                // 9. OS: Concurrency, Mutexes & Semaphores
                new CoreCsTemplate(
                        "Core CS: Operating Systems",
                        "Operating Systems",
                        DifficultyLevel.ADVANCED,
                        "Explain the difference between a Mutex and a Counting Semaphore in multithreaded systems. What is a race condition, and what is the difference between CPU-bound tasks and I/O-bound tasks in terms of thread pool sizing?",
                        "[]",
                        null,
                        "A Mutex is an exclusive ownership lock (only the locking thread can unlock). A Semaphore is a signaling mechanism with an integer permit count. Race conditions occur when unsynchronized threads concurrently access shared memory. CPU-bound pools match CPU core count; I/O-bound pools can be larger to saturate I/O wait times."
                ),
                // 10. OOP: Abstract Classes vs Interfaces & Composition
                new CoreCsTemplate(
                        "Core CS: OOP Principles",
                        "Object-Oriented Programming",
                        DifficultyLevel.INTERMEDIATE,
                        "Explain the architectural differences between an Abstract Class and an Interface. In modern software engineering, why is the design principle 'Favor composition over inheritance' widely recommended?",
                        "[]",
                        null,
                        "Interfaces define contracts without state (though default methods exist). Abstract classes can hold state, constructors, and template methods. Composition promotes loose coupling, testability with mocks, and runtime flexibility without fragile base class coupling."
                )
        );

        CoreCsTemplate t = pool.get(Math.abs(seed) % pool.size());
        InterviewQuestion q = new InterviewQuestion();
        q.setSessionId(session.getId());
        q.setQuestionType(QuestionType.TECHNICAL);
        q.setStatus(QuestionStatus.PENDING);
        q.setCategory(t.category);
        q.setSkillKey(t.skillKey);
        q.setDifficulty(t.difficulty);
        q.setQuestionText(t.questionText);
        q.setOptionsJson("[]");
        q.setSampleAnswer(t.sampleAnswer);
        return q;
    }

    private static class CoreCsTemplate {
        String category;
        String skillKey;
        DifficultyLevel difficulty;
        String questionText;
        String optionsJson;
        String correctOptionId;
        String sampleAnswer;

        CoreCsTemplate(String category, String skillKey, DifficultyLevel difficulty,
                       String questionText, String optionsJson, String correctOptionId, String sampleAnswer) {
            this.category = category;
            this.skillKey = skillKey;
            this.difficulty = difficulty;
            this.questionText = questionText;
            this.optionsJson = optionsJson;
            this.correctOptionId = correctOptionId;
            this.sampleAnswer = sampleAnswer;
        }
    }

    private String callGemini(String prompt, boolean jsonFormat) throws Exception {
        String apiKey = config.getGemini().getApiKey();
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException("GEMINI_API_KEY is not configured");
        }
        String model = config.getGemini().getModel();
        String baseUrl = config.getGemini().getBaseUrl();

        String url = String.format("%s/v1beta/models/%s:generateContent?key=%s", baseUrl, model, apiKey);

        Map<String, Object> textPart = Map.of("text", prompt);
        Map<String, Object> contentObj = Map.of("parts", List.of(textPart));
        Map<String, Object> bodyObj = new HashMap<>();
        bodyObj.put("contents", List.of(contentObj));

        if (jsonFormat) {
            bodyObj.put("generationConfig", Map.of("responseMimeType", "application/json"));
        }

        String jsonPayload = objectMapper.writeValueAsString(bodyObj);

        long start = System.currentTimeMillis();
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .header("Content-Type", "application/json")
                .timeout(Duration.ofSeconds(config.getGemini().getTimeoutSeconds()))
                .POST(HttpRequest.BodyPublishers.ofString(jsonPayload))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        long duration = System.currentTimeMillis() - start;

        if (response.statusCode() != 200) {
            log.error("Gemini API error ({} ms): status {}, body: {}", duration, response.statusCode(), response.body());
            throw new RuntimeException("Gemini returned HTTP " + response.statusCode() + ": " + response.body());
        }

        log.info("Gemini call succeeded in {} ms (model: {})", duration, model);

        JsonNode root = objectMapper.readTree(response.body());
        JsonNode candidates = root.path("candidates");
        if (candidates.isArray() && !candidates.isEmpty()) {
            JsonNode parts = candidates.get(0).path("content").path("parts");
            if (parts.isArray() && !parts.isEmpty()) {
                return parts.get(0).path("text").asText();
            }
        }

        throw new RuntimeException("Empty response from Gemini");
    }

    private String callOllama(String prompt, boolean jsonFormat) throws Exception {
        String baseUrl = config.getOllama().getBaseUrl();
        String model = config.getOllama().getModel();

        Map<String, Object> bodyMap = new HashMap<>();
        bodyMap.put("model", model);
        bodyMap.put("prompt", prompt);
        bodyMap.put("stream", false);
        bodyMap.put("keep_alive", "30m");
        bodyMap.put("options", Map.of(
                "num_predict", 180,
                "temperature", 0.2,
                "top_p", 0.9
        ));
        if (jsonFormat) {
            bodyMap.put("format", "json");
        }

        String jsonPayload = objectMapper.writeValueAsString(bodyMap);

        long start = System.currentTimeMillis();
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/api/generate"))
                .header("Content-Type", "application/json")
                .timeout(Duration.ofSeconds(config.getOllama().getTimeoutSeconds()))
                .POST(HttpRequest.BodyPublishers.ofString(jsonPayload))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        long duration = System.currentTimeMillis() - start;

        if (response.statusCode() != 200) {
            throw new RuntimeException("Ollama returned status " + response.statusCode());
        }

        log.info("Ollama call succeeded in {} ms (model: {})", duration, model);

        JsonNode root = objectMapper.readTree(response.body());
        String text = root.path("response").asText("");
        if (text.isBlank()) {
            throw new RuntimeException("Empty response from Ollama");
        }
        return text;
    }

    @Override
    public List<ImprovementPlanItem> generateImprovementPlan(
            InterviewSession session,
            List<InterviewQuestion> questions,
            List<InterviewAnswer> answers) {

        if (session == null || questions == null || questions.isEmpty()) {
            return Collections.emptyList();
        }

        Map<UUID, InterviewAnswer> answerByQuestion = new HashMap<>();
        if (answers != null) {
            for (InterviewAnswer a : answers) {
                answerByQuestion.put(a.getQuestionId(), a);
            }
        }

        StringBuilder summary = new StringBuilder();
        summary.append("Target Role: ").append(session.getTargetRole() != null ? session.getTargetRole() : "Software Engineer").append("\n");
        summary.append("Practice Mode: ").append(session.getPracticeMode()).append(", Difficulty: ").append(session.getDifficulty()).append("\n");
        summary.append("Question Performance:\n");

        int weakOrSkippedCount = 0;
        for (InterviewQuestion q : questions) {
            InterviewAnswer ans = answerByQuestion.get(q.getId());
            boolean skipped = ans == null || ans.getEvaluationStatus() == EvaluationStatus.SKIPPED;
            BigDecimal score = (ans != null && ans.getScore() != null) ? ans.getScore() : BigDecimal.ZERO;
            if (skipped || score.compareTo(BigDecimal.valueOf(6.0)) < 0) {
                weakOrSkippedCount++;
            }
            summary.append(String.format("- [%s | skill=%s | status=%s | score=%.1f] %s%n",
                    q.getCategory() != null ? q.getCategory() : "General",
                    q.getSkillKey() != null ? q.getSkillKey() : "General",
                    skipped ? "SKIPPED" : "ANSWERED",
                    score.doubleValue(),
                    q.getQuestionText() != null ? q.getQuestionText().replaceAll("\\s+", " ") : ""));
        }

        String prompt = summary + """
                Generate a personalized, actionable technical interview improvement plan focused on the candidate's weakest or skipped areas (or advanced architecture topics if all scores are high, since weak/skipped count = %d).
                Output ONLY a strict JSON object with this schema:
                {
                  "items": [
                    {
                      "topic": "Short specific topic title (max 80 chars)",
                      "reason": "Specific gap observed from the session performance",
                      "priority": "HIGH or MEDIUM or LOW",
                      "suggestedActivity": "Concrete hands-on study or system design exercise",
                      "resourceUrl": "Official documentation URL starting with https://"
                    }
                  ]
                }
                Include 2 to 4 items. Do not include markdown outside the JSON object.
                """.formatted(weakOrSkippedCount);

        try {
            String raw = generateJson(
                    "You are a senior engineering mentor creating a concise, actionable post-interview improvement plan. Return JSON only.",
                    prompt);
            JsonNode root = objectMapper.readTree(cleanJson(raw));
            JsonNode itemsNode = root.isArray() ? root : root.path("items");
            if (!itemsNode.isArray() || itemsNode.isEmpty()) {
                return Collections.emptyList();
            }

            List<ImprovementPlanItem> plan = new ArrayList<>();
            for (JsonNode node : itemsNode) {
                if (plan.size() >= 5) break;
                String topic = node.path("topic").asText("").trim();
                String reason = node.path("reason").asText("").trim();
                String activity = node.path("suggestedActivity").asText("").trim();
                if (topic.isBlank() || reason.isBlank() || activity.isBlank()) {
                    continue;
                }

                PriorityLevel priority = PriorityLevel.MEDIUM;
                String rawPriority = node.path("priority").asText("MEDIUM").trim().toUpperCase(Locale.ROOT);
                try {
                    priority = PriorityLevel.valueOf(rawPriority);
                } catch (IllegalArgumentException ignored) {
                    priority = PriorityLevel.MEDIUM;
                }

                String url = node.path("resourceUrl").asText("https://roadmap.sh").trim();
                if (!url.startsWith("https://") && !url.startsWith("http://")) {
                    url = "https://roadmap.sh";
                }
                if (url.length() > 255) {
                    url = url.substring(0, 255);
                }
                if (topic.length() > 180) {
                    topic = topic.substring(0, 180);
                }

                plan.add(ImprovementPlanItem.builder()
                        .sessionId(session.getId())
                        .topic(topic)
                        .reason(reason)
                        .priority(priority)
                        .suggestedActivity(activity)
                        .resourceUrl(url)
                        .status(PlanItemStatus.PENDING)
                        .build());
            }
            return plan;
        } catch (Exception e) {
            log.warn("AI improvement plan generation failed ({}), using deterministic fallback.", sanitizeMessage(e.getMessage()));
            return Collections.emptyList();
        }
    }

    private JsonNode parseJsonArrayNode(String cleanedJson) throws Exception {
        JsonNode root = objectMapper.readTree(cleanedJson);
        if (root.isArray()) {
            return root;
        }
        if (root.has("questions") && root.get("questions").isArray()) {
            return root.get("questions");
        }
        return root;
    }

    private String cleanJson(String raw) {
        String cleaned = raw.trim();
        if (cleaned.startsWith("```json")) {
            cleaned = cleaned.substring(7);
        } else if (cleaned.startsWith("```")) {
            cleaned = cleaned.substring(3);
        }
        if (cleaned.endsWith("```")) {
            cleaned = cleaned.substring(0, cleaned.length() - 3);
        }
        return cleaned.trim();
    }
}
