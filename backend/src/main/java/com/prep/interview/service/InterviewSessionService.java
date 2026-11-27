package com.prep.interview.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.prep.interview.dto.request.CreateSessionRequestDto;
import com.prep.interview.dto.request.SubmitAnswerRequestDto;
import com.prep.interview.dto.response.*;
import com.prep.interview.entity.*;
import com.prep.interview.enums.*;
import com.prep.interview.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.*;

@Service
public class InterviewSessionService {

    private static final Logger log = LoggerFactory.getLogger(InterviewSessionService.class);

    private final InterviewSessionRepository sessionRepository;
    private final InterviewQuestionRepository questionRepository;
    private final InterviewAnswerRepository answerRepository;
    private final AnswerFeedbackRepository feedbackRepository;
    private final CandidateProfileRepository profileRepository;
    private final CandidateProfileService profileService;
    private final ResumeVectorService resumeVectorService;
    private final AiService aiService;
    private final CandidateQuestionPerformanceRepository candidatePerformanceRepository;
    private final SkillAssessmentRepository skillAssessmentRepository;
    private final ImprovementPlanItemRepository improvementPlanItemRepository;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public InterviewSessionService(InterviewSessionRepository sessionRepository,
                                  InterviewQuestionRepository questionRepository,
                                  InterviewAnswerRepository answerRepository,
                                  AnswerFeedbackRepository feedbackRepository,
                                  CandidateProfileRepository profileRepository,
                                  CandidateProfileService profileService,
                                  ResumeVectorService resumeVectorService,
                                  AiService aiService,
                                  CandidateQuestionPerformanceRepository candidatePerformanceRepository,
                                  SkillAssessmentRepository skillAssessmentRepository,
                                  ImprovementPlanItemRepository improvementPlanItemRepository) {
        this.sessionRepository = sessionRepository;
        this.questionRepository = questionRepository;
        this.answerRepository = answerRepository;
        this.feedbackRepository = feedbackRepository;
        this.profileRepository = profileRepository;
        this.profileService = profileService;
        this.resumeVectorService = resumeVectorService;
        this.aiService = aiService;
        this.candidatePerformanceRepository = candidatePerformanceRepository;
        this.skillAssessmentRepository = skillAssessmentRepository;
        this.improvementPlanItemRepository = improvementPlanItemRepository;
    }

    @Transactional
    public SessionResponseDto createSession(CreateSessionRequestDto request) {
        log.info("Creating new interview session for candidateProfileId: {}, role: {}, mode: {}, limit: {}",
                request.getCandidateProfileId(), request.getTargetRole(), request.getPracticeMode(), request.getQuestionLimit());

        if (request.getCandidateProfileId() == null) {
            throw new IllegalArgumentException("candidateProfileId is required to start an interview session");
        }

        CandidateProfile profile = profileRepository.findById(request.getCandidateProfileId())
                .orElseThrow(() -> new IllegalArgumentException("Candidate profile not found: " + request.getCandidateProfileId()));

        CandidateProfileDto profileDto = profileService.mapToDto(profile);

        InterviewSession session = new InterviewSession();
        session.setCandidateProfileId(profile.getId());
        session.setUserId(profile.getUserId()); // Isolated per user, null for guest
        session.setJobDescriptionId(request.getJobDescriptionId());
        session.setTargetRole(request.getTargetRole() != null ? request.getTargetRole() : profile.getTargetRole());
        session.setPracticeMode(request.getPracticeMode());
        session.setInterviewType(request.getInterviewType());
        session.setDifficulty(request.getDifficulty());
        int questionLimit = request.getQuestionLimit() != null && request.getQuestionLimit() > 0 ? request.getQuestionLimit() : 10;
        session.setQuestionLimit(questionLimit);
        session.setStatus(SessionStatus.IN_PROGRESS);
        session.setCurrentStage(request.getPracticeMode() == PracticeMode.MCQ ? SessionStage.MCQ : SessionStage.VOICE);
        session.setCurrentQuestionNumber(1);
        session.setStartedAt(Instant.now());

        InterviewSession savedSession = sessionRepository.save(session);

        // Retrieve PGVector semantic context to reinforce RAG grounding from Postgres vector_store
        List<String> vectorChunks = new ArrayList<>();
        var docs = resumeVectorService.findRelevantResumeContext(
                profile.getId(),
                profile.getResumeDocumentId(),
                "technical skills, programming languages, databases, frameworks, backend, frontend, projects architecture",
                8);
        if (docs != null && !docs.isEmpty()) {
            vectorChunks = docs.stream().map(org.springframework.ai.document.Document::getText).filter(Objects::nonNull).toList();
        }
        log.info("Grounded session with {} PGVector semantic chunks from Postgres vector_store for candidate: {}",
                vectorChunks.size(), profile.getFullName());

        // Generate tailored questions with 60% skills / 30% projects / 10% DSA-CoreCS ratio and PGVector context
        List<InterviewQuestion> questions = aiService.generateInterviewQuestions(savedSession, profileDto, questionLimit, vectorChunks);
        questionRepository.saveAll(questions);

        log.info("Successfully created interview session {} with {} questions for candidate '{}' (userId: {})",
                savedSession.getId(), questions.size(), profile.getFullName(), savedSession.getUserId());

        return mapToSessionDto(savedSession);
    }

    public SessionResponseDto getSession(UUID sessionId) {
        InterviewSession session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new IllegalArgumentException("Session not found: " + sessionId));
        return mapToSessionDto(session);
    }

    public List<PublicQuestionDto> getQuestionsForSession(UUID sessionId) {
        List<InterviewQuestion> questions = questionRepository.findBySessionIdOrderBySequenceNumberAsc(sessionId);
        int total = questions.size();
        return questions.stream()
                .map(q -> mapToPublicQuestionDto(q, total))
                .toList();
    }

    public PublicQuestionDto getCurrentQuestion(UUID sessionId) {
        InterviewSession session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new IllegalArgumentException("Session not found: " + sessionId));

        if (session.getStatus() == SessionStatus.COMPLETED || session.getCompletedAt() != null) {
            log.info("Session {} is already completed. No current question available.", sessionId);
            return null;
        }

        List<InterviewQuestion> questions = questionRepository.findBySessionIdOrderBySequenceNumberAsc(sessionId);
        if (questions.isEmpty()) {
            throw new IllegalStateException("No questions found for session: " + sessionId);
        }

        int maxLimit = Math.min(questions.size(), session.getQuestionLimit() != null && session.getQuestionLimit() > 0 ? session.getQuestionLimit() : questions.size());

        List<InterviewAnswer> existingAnswers = answerRepository.findBySessionIdOrderBySubmittedAtAsc(sessionId);
        Set<UUID> resolvedQuestionIds = new HashSet<>();
        for (InterviewAnswer a : existingAnswers) {
            resolvedQuestionIds.add(a.getQuestionId());
        }

        InterviewQuestion nextPending = null;
        for (InterviewQuestion q : questions) {
            if (q.getSequenceNumber() <= maxLimit && !resolvedQuestionIds.contains(q.getId())) {
                nextPending = q;
                break;
            }
        }

        if (nextPending == null) {
            log.info("All {} questions in session {} have been resolved. Marking session completed.", maxLimit, sessionId);
            completeSessionIdempotent(session, questions, existingAnswers);
            return null;
        }

        if (!Objects.equals(session.getCurrentQuestionNumber(), nextPending.getSequenceNumber())) {
            session.setCurrentQuestionNumber(nextPending.getSequenceNumber());
            sessionRepository.save(session);
        }

        return mapToPublicQuestionDto(nextPending, maxLimit);
    }

    @Transactional
    public AnswerEvaluationResponseDto submitAnswer(UUID sessionId, SubmitAnswerRequestDto request) {
        InterviewSession session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new IllegalArgumentException("Session not found: " + sessionId));

        if (session.getStatus() == SessionStatus.COMPLETED) {
            log.warn("Attempt to submit answer for already completed session: {}", sessionId);
            throw new IllegalStateException("Interview session is already completed.");
        }

        InterviewQuestion question = questionRepository.findById(request.getQuestionId())
                .orElseThrow(() -> new IllegalArgumentException("Question not found: " + request.getQuestionId()));

        Optional<InterviewAnswer> existing = answerRepository.findBySessionIdAndQuestionId(sessionId, question.getId());
        if (existing.isPresent()) {
            log.warn("Question {} in session {} has already been submitted. Returning existing record.", question.getId(), sessionId);
            InterviewAnswer prev = existing.get();
            return buildExistingEvaluationResponse(session, question, prev);
        }

        String candidateText = request.getTranscriptText() != null && !request.getTranscriptText().isBlank() ?
                request.getTranscriptText().trim() : (request.getAnswerText() != null ? request.getAnswerText().trim() : "");

        AnswerEvaluationResponseDto.AnswerFeedbackDto feedback;
        BigDecimal score;

        if (question.getQuestionType() == QuestionType.MCQ) {
            boolean isCorrect = question.getCorrectOptionId() != null &&
                    question.getCorrectOptionId().equalsIgnoreCase(request.getSelectedOptionId());
            score = isCorrect ? BigDecimal.valueOf(10.0) : BigDecimal.valueOf(0.0);

            feedback = AnswerEvaluationResponseDto.AnswerFeedbackDto.builder()
                    .overallScore(score)
                    .correctnessScore(score)
                    .completenessScore(BigDecimal.valueOf(10.0))
                    .reasoningScore(score)
                    .clarityScore(BigDecimal.valueOf(10.0))
                    .correctOptionId(question.getCorrectOptionId())
                    .strengths(isCorrect ? List.of("Selected authoritative benchmark answer") : Collections.emptyList())
                    .missingConcepts(!isCorrect ? List.of("Review foundational technical concepts") : Collections.emptyList())
                    .incorrectConcepts(Collections.emptyList())
                    .explanation(isCorrect ?
                            "Correct! " + (question.getSampleAnswer() != null ? question.getSampleAnswer() : "Your selection is right.") :
                            "Incorrect. Correct option is " + question.getCorrectOptionId() + ". " +
                                    (question.getSampleAnswer() != null ? question.getSampleAnswer() : ""))
                    .improvedAnswer("Option " + question.getCorrectOptionId() + ": " +
                            (question.getSampleAnswer() != null ? question.getSampleAnswer() : ""))
                    .build();
        } else {
            feedback = aiService.evaluateAnswer(
                    question.getQuestionText(),
                    candidateText,
                    question.getSampleAnswer(),
                    question.getQuestionType().name());
            score = feedback.getOverallScore();
        }

        InterviewAnswer answer = new InterviewAnswer();
        answer.setSessionId(sessionId);
        answer.setQuestionId(question.getId());
        answer.setTranscriptText(candidateText.isBlank() ? null : candidateText);
        answer.setAnswerText(candidateText.isBlank() ? null : candidateText);
        answer.setSelectedOptionId(request.getSelectedOptionId());
        answer.setAnswerDurationSeconds(request.getAnswerDurationSeconds() != null ? request.getAnswerDurationSeconds() : 30);
        answer.setScore(score);
        answer.setEvaluationStatus(EvaluationStatus.COMPLETED);
        InterviewAnswer savedAnswer = answerRepository.save(answer);

        // Persist AnswerFeedback entity to database
        try {
            AnswerFeedback af = AnswerFeedback.builder()
                    .answerId(savedAnswer.getId())
                    .overallScore(feedback.getOverallScore())
                    .correctnessScore(feedback.getCorrectnessScore())
                    .completenessScore(feedback.getCompletenessScore())
                    .reasoningScore(feedback.getReasoningScore())
                    .clarityScore(feedback.getClarityScore())
                    .explanation(feedback.getExplanation() != null ? feedback.getExplanation() : "Evaluated response.")
                    .improvedAnswer(feedback.getImprovedAnswer())
                    .strengthsJson(objectMapper.writeValueAsString(feedback.getStrengths() != null ? feedback.getStrengths() : List.of()))
                    .missingConceptsJson(objectMapper.writeValueAsString(feedback.getMissingConcepts() != null ? feedback.getMissingConcepts() : List.of()))
                    .incorrectConceptsJson(objectMapper.writeValueAsString(feedback.getIncorrectConcepts() != null ? feedback.getIncorrectConcepts() : List.of()))
                    .rubricVersion("1.0")
                    .build();
            feedbackRepository.save(af);
        } catch (Exception e) {
            log.error("Failed to persist AnswerFeedback: {}", e.getMessage());
        }

        // Personalized Learning: Update CandidateQuestionPerformance if authenticated user
        boolean isCorrectAnswer = score.compareTo(BigDecimal.valueOf(6.0)) >= 0;
        if (session.getUserId() != null) {
            updateCandidateQuestionPerformance(session.getUserId(), session.getId(), question, score, isCorrectAnswer);
        }

        question.setStatus(QuestionStatus.ANSWERED);
        questionRepository.save(question);

        List<InterviewQuestion> allQuestions = questionRepository.findBySessionIdOrderBySequenceNumberAsc(sessionId);
        int maxLimit = Math.min(allQuestions.size(), session.getQuestionLimit() != null && session.getQuestionLimit() > 0 ? session.getQuestionLimit() : allQuestions.size());

        List<InterviewAnswer> allAnswers = answerRepository.findBySessionIdOrderBySubmittedAtAsc(sessionId);
        Set<UUID> resolvedIds = new HashSet<>();
        for (InterviewAnswer a : allAnswers) {
            resolvedIds.add(a.getQuestionId());
        }

        boolean isSessionComplete = resolvedIds.size() >= maxLimit;
        if (isSessionComplete) {
            session.setStatus(SessionStatus.COMPLETED);
            session.setCurrentStage(SessionStage.COMPLETED);
            session.setCompletedAt(Instant.now());
            updateSessionScores(session, allQuestions, allAnswers);
            sessionRepository.save(session);
            persistSessionAnalytics(session, allQuestions, allAnswers);
        } else {
            session.setCurrentQuestionNumber(resolvedIds.size() + 1);
            sessionRepository.save(session);
        }

        return AnswerEvaluationResponseDto.builder()
                .answerId(savedAnswer.getId())
                .sessionId(session.getId())
                .questionId(question.getId())
                .evaluationStatus(EvaluationStatus.COMPLETED)
                .score(score)
                .feedback(feedback)
                .isSessionComplete(isSessionComplete)
                .nextQuestionAvailable(!isSessionComplete)
                .build();
    }

    @Transactional
    public SkipQuestionResponseDto skipQuestion(UUID sessionId, com.prep.interview.dto.request.SkipQuestionRequestDto request) {
        InterviewSession session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new IllegalArgumentException("Session not found: " + sessionId));

        if (session.getStatus() == SessionStatus.COMPLETED) {
            log.warn("Attempt to skip question in already completed session: {}", sessionId);
            return SkipQuestionResponseDto.builder()
                    .sessionId(sessionId)
                    .questionId(request.getQuestionId())
                    .isSessionComplete(true)
                    .nextQuestionAvailable(false)
                    .currentQuestionNumber(session.getCurrentQuestionNumber())
                    .totalQuestions(session.getQuestionLimit())
                    .status("COMPLETED")
                    .build();
        }

        InterviewQuestion question = questionRepository.findById(request.getQuestionId())
                .orElseThrow(() -> new IllegalArgumentException("Question not found: " + request.getQuestionId()));

        Optional<InterviewAnswer> existing = answerRepository.findBySessionIdAndQuestionId(sessionId, question.getId());
        if (existing.isEmpty()) {
            InterviewAnswer answer = new InterviewAnswer();
            answer.setSessionId(sessionId);
            answer.setQuestionId(question.getId());
            answer.setTranscriptText(null);
            answer.setAnswerText(null);
            answer.setSelectedOptionId(null);
            answer.setAnswerDurationSeconds(request.getDurationSeconds() != null ? request.getDurationSeconds() : 0);
            answer.setScore(BigDecimal.ZERO);
            answer.setEvaluationStatus(EvaluationStatus.SKIPPED);
            answerRepository.save(answer);

            question.setStatus(QuestionStatus.SKIPPED);
            questionRepository.save(question);

            // Personalized Learning: Track skipped question for revision if authenticated
            if (session.getUserId() != null) {
                updateCandidateQuestionPerformance(session.getUserId(), session.getId(), question, BigDecimal.ZERO, false);
            }
        }

        List<InterviewQuestion> allQuestions = questionRepository.findBySessionIdOrderBySequenceNumberAsc(sessionId);
        int maxLimit = Math.min(allQuestions.size(), session.getQuestionLimit() != null && session.getQuestionLimit() > 0 ? session.getQuestionLimit() : allQuestions.size());

        List<InterviewAnswer> allAnswers = answerRepository.findBySessionIdOrderBySubmittedAtAsc(sessionId);
        Set<UUID> resolvedIds = new HashSet<>();
        for (InterviewAnswer a : allAnswers) {
            resolvedIds.add(a.getQuestionId());
        }

        boolean isSessionComplete = resolvedIds.size() >= maxLimit;
        if (isSessionComplete) {
            session.setStatus(SessionStatus.COMPLETED);
            session.setCurrentStage(SessionStage.COMPLETED);
            session.setCompletedAt(Instant.now());
            updateSessionScores(session, allQuestions, allAnswers);
            sessionRepository.save(session);
            persistSessionAnalytics(session, allQuestions, allAnswers);
        } else {
            session.setCurrentQuestionNumber(resolvedIds.size() + 1);
            sessionRepository.save(session);
        }

        return SkipQuestionResponseDto.builder()
                .sessionId(sessionId)
                .questionId(question.getId())
                .isSessionComplete(isSessionComplete)
                .nextQuestionAvailable(!isSessionComplete)
                .currentQuestionNumber(session.getCurrentQuestionNumber())
                .totalQuestions(maxLimit)
                .status(isSessionComplete ? "COMPLETED" : "IN_PROGRESS")
                .build();
    }

    private void updateCandidateQuestionPerformance(UUID userId, UUID sessionId, InterviewQuestion question, BigDecimal score, boolean isCorrect) {
        try {
            Optional<CandidateQuestionPerformance> opt = candidatePerformanceRepository.findByUserIdAndQuestionText(userId, question.getQuestionText());
            CandidateQuestionPerformance perf;
            if (opt.isPresent()) {
                perf = opt.get();
                perf.setAttemptCount(perf.getAttemptCount() + 1);
                perf.setLastAttemptDate(Instant.now());
                perf.setLastScore(score);
                perf.setLastSessionId(sessionId);

                if (isCorrect) {
                    perf.setCorrectCount(perf.getCorrectCount() + 1);
                    perf.setConsecutiveIncorrectCount(0);
                    perf.setNeedsRevision(false);
                } else {
                    perf.setConsecutiveIncorrectCount(perf.getConsecutiveIncorrectCount() + 1);
                    perf.setNeedsRevision(true);
                }
            } else {
                perf = CandidateQuestionPerformance.builder()
                        .userId(userId)
                        .questionText(question.getQuestionText())
                        .questionType(question.getQuestionType())
                        .category(question.getCategory())
                        .skillKey(question.getSkillKey())
                        .difficulty(question.getDifficulty())
                        .optionsJson(question.getOptionsJson())
                        .correctOptionId(question.getCorrectOptionId())
                        .sampleAnswer(question.getSampleAnswer())
                        .lastAttemptDate(Instant.now())
                        .attemptCount(1)
                        .correctCount(isCorrect ? 1 : 0)
                        .consecutiveIncorrectCount(isCorrect ? 0 : 1)
                        .lastScore(score)
                        .needsRevision(!isCorrect)
                        .lastSessionId(sessionId)
                        .build();
            }
            candidatePerformanceRepository.save(perf);
            log.info("Persisted CandidateQuestionPerformance for user: {}, questionId: {}, score: {}, needsRevision: {}",
                    userId, question.getId(), score, perf.getNeedsRevision());
        } catch (Exception e) {
            log.error("Failed to update CandidateQuestionPerformance: {}", e.getMessage(), e);
        }
    }

    private void persistSessionAnalytics(InterviewSession session, List<InterviewQuestion> questions, List<InterviewAnswer> answers) {
        try {
            Map<String, List<BigDecimal>> categoryScores = new HashMap<>();
            Map<UUID, InterviewAnswer> ansMap = new HashMap<>();
            for (InterviewAnswer a : answers) {
                ansMap.put(a.getQuestionId(), a);
            }

            for (InterviewQuestion q : questions) {
                InterviewAnswer a = ansMap.get(q.getId());
                if (a != null && a.getEvaluationStatus() == EvaluationStatus.COMPLETED) {
                    BigDecimal s = a.getScore() != null ? a.getScore() : BigDecimal.ZERO;
                    String skill = q.getCategory() != null ? q.getCategory() : "General";
                    categoryScores.computeIfAbsent(skill, k -> new ArrayList<>()).add(s);
                }
            }

            skillAssessmentRepository.deleteBySessionId(session.getId());
            for (Map.Entry<String, List<BigDecimal>> entry : categoryScores.entrySet()) {
                BigDecimal avg = entry.getValue().stream()
                        .reduce(BigDecimal.ZERO, BigDecimal::add)
                        .divide(BigDecimal.valueOf(entry.getValue().size()), 1, RoundingMode.HALF_UP);

                SkillAssessment sa = SkillAssessment.builder()
                        .sessionId(session.getId())
                        .skillKey(entry.getKey().toLowerCase().replace(" ", "_"))
                        .skillName(entry.getKey())
                        .score(avg)
                        .maxScore(BigDecimal.valueOf(10.0))
                        .evidenceCount(entry.getValue().size())
                        .confidenceLevel(entry.getValue().size() >= 2 ? ConfidenceLevel.HIGH : ConfidenceLevel.MEDIUM)
                        .build();
                skillAssessmentRepository.save(sa);
            }

            improvementPlanItemRepository.deleteBySessionId(session.getId());
            List<ImprovementPlanItem> aiPlan = aiService.generateImprovementPlan(session, questions, answers);
            if (aiPlan != null && !aiPlan.isEmpty()) {
                improvementPlanItemRepository.saveAll(aiPlan);
                return;
            }

            Set<String> weakCategories = new HashSet<>();
            for (InterviewQuestion q : questions) {
                InterviewAnswer a = ansMap.get(q.getId());
                boolean isSkipped = a != null && a.getEvaluationStatus() == EvaluationStatus.SKIPPED;
                BigDecimal s = a != null && a.getScore() != null ? a.getScore() : BigDecimal.ZERO;
                if (isSkipped || s.compareTo(BigDecimal.valueOf(6.0)) < 0) {
                    String cat = q.getCategory() != null ? q.getCategory() : "Technical Architecture";
                    if (!weakCategories.contains(cat)) {
                        weakCategories.add(cat);
                        ImprovementPlanItem item = ImprovementPlanItem.builder()
                                .sessionId(session.getId())
                                .topic(cat)
                                .reason(isSkipped ? "Question was skipped during assessment." : "Scored below proficient threshold (< 6.0/10).")
                                .priority(isSkipped ? PriorityLevel.HIGH : PriorityLevel.MEDIUM)
                                .suggestedActivity("Deep dive into " + (q.getSkillKey() != null ? q.getSkillKey() : cat) + " architecture, trade-offs and error handling.")
                                .resourceUrl(getOfficialDocUrl(cat))
                                .status(PlanItemStatus.PENDING)
                                .build();
                        improvementPlanItemRepository.save(item);
                    }
                }
            }

            if (weakCategories.isEmpty()) {
                ImprovementPlanItem item = ImprovementPlanItem.builder()
                        .sessionId(session.getId())
                        .topic("Distributed Systems & Observability")
                        .reason("Exceptional performance on core questions. Target advanced architecture mastery.")
                        .priority(PriorityLevel.LOW)
                        .suggestedActivity("Explore OpenTelemetry metrics, distributed tracing, and high-concurrency event loops.")
                        .resourceUrl("https://opentelemetry.io/docs/")
                        .status(PlanItemStatus.PENDING)
                        .build();
                improvementPlanItemRepository.save(item);
            }
        } catch (Exception e) {
            log.error("Failed to persist session analytics: {}", e.getMessage(), e);
        }
    }

    private String getOfficialDocUrl(String category) {
        if (category == null) return "https://developer.mozilla.org/";
        String lower = category.toLowerCase();
        if (lower.contains("postgres") || lower.contains("database") || lower.contains("sql")) {
            return "https://www.postgresql.org/docs/current/";
        }
        if (lower.contains("spring") || lower.contains("java")) {
            return "https://spring.io/projects/spring-boot";
        }
        if (lower.contains("next") || lower.contains("react") || lower.contains("front")) {
            return "https://nextjs.org/docs";
        }
        if (lower.contains("fastapi") || lower.contains("python") || lower.contains("ml")) {
            return "https://fastapi.tiangolo.com/";
        }
        if (lower.contains("node") || lower.contains("express") || lower.contains("async")) {
            return "https://nodejs.org/api/";
        }
        return "https://developer.mozilla.org/en-US/docs/Learn/Server-side";
    }

    private void completeSessionIdempotent(InterviewSession session, List<InterviewQuestion> questions, List<InterviewAnswer> answers) {
        if (session.getStatus() != SessionStatus.COMPLETED) {
            session.setStatus(SessionStatus.COMPLETED);
            session.setCurrentStage(SessionStage.COMPLETED);
            if (session.getCompletedAt() == null) {
                session.setCompletedAt(Instant.now());
            }
            updateSessionScores(session, questions, answers);
            sessionRepository.save(session);
            persistSessionAnalytics(session, questions, answers);
        }
    }

    private void updateSessionScores(InterviewSession session, List<InterviewQuestion> questions, List<InterviewAnswer> answers) {
        BigDecimal totalScore = BigDecimal.ZERO;
        int completedCount = 0;
        BigDecimal mcqTotal = BigDecimal.ZERO;
        int mcqCount = 0;
        BigDecimal voiceTotal = BigDecimal.ZERO;
        int voiceCount = 0;

        Map<UUID, InterviewQuestion> questionMap = new HashMap<>();
        for (InterviewQuestion q : questions) {
            questionMap.put(q.getId(), q);
        }

        for (InterviewAnswer a : answers) {
            if (a.getEvaluationStatus() == EvaluationStatus.COMPLETED) {
                BigDecimal s = a.getScore() != null ? a.getScore() : BigDecimal.ZERO;
                totalScore = totalScore.add(s);
                completedCount++;

                InterviewQuestion q = questionMap.get(a.getQuestionId());
                if (q != null && q.getQuestionType() == QuestionType.MCQ) {
                    mcqTotal = mcqTotal.add(s);
                    mcqCount++;
                } else if (q != null) {
                    voiceTotal = voiceTotal.add(s);
                    voiceCount++;
                }
            }
        }

        BigDecimal overall = completedCount > 0 ?
                totalScore.divide(BigDecimal.valueOf(completedCount), 1, RoundingMode.HALF_UP) :
                BigDecimal.ZERO;
        session.setOverallScore(overall);

        if (mcqCount > 0) {
            session.setMcqScore(mcqTotal.divide(BigDecimal.valueOf(mcqCount), 1, RoundingMode.HALF_UP));
        }
        if (voiceCount > 0) {
            session.setVoiceScore(voiceTotal.divide(BigDecimal.valueOf(voiceCount), 1, RoundingMode.HALF_UP));
        }
    }

    private AnswerEvaluationResponseDto buildExistingEvaluationResponse(
            InterviewSession session,
            InterviewQuestion question,
            InterviewAnswer answer) {

        boolean isCorrect = answer.getScore() != null && answer.getScore().compareTo(BigDecimal.valueOf(6.0)) >= 0;
        boolean isComplete = session.getStatus() == SessionStatus.COMPLETED;

        return AnswerEvaluationResponseDto.builder()
                .answerId(answer.getId())
                .sessionId(session.getId())
                .questionId(question.getId())
                .evaluationStatus(answer.getEvaluationStatus())
                .score(answer.getScore())
                .feedback(AnswerEvaluationResponseDto.AnswerFeedbackDto.builder()
                        .overallScore(answer.getScore())
                        .correctnessScore(answer.getScore())
                        .completenessScore(BigDecimal.valueOf(8.0))
                        .reasoningScore(answer.getScore())
                        .clarityScore(BigDecimal.valueOf(8.0))
                        .correctOptionId(question.getCorrectOptionId())
                        .strengths(List.of("Submitted previously"))
                        .missingConcepts(Collections.emptyList())
                        .incorrectConcepts(Collections.emptyList())
                        .explanation(isCorrect ? "Correct answer recorded." : "Answer recorded.")
                        .improvedAnswer(question.getSampleAnswer() != null ? question.getSampleAnswer() : "")
                        .build())
                .isSessionComplete(isComplete)
                .nextQuestionAvailable(!isComplete)
                .build();
    }

    public SessionResultDto getSessionResult(UUID sessionId) {
        InterviewSession session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new IllegalArgumentException("Session not found: " + sessionId));

        List<InterviewQuestion> questions = questionRepository.findBySessionIdOrderBySequenceNumberAsc(sessionId);
        List<InterviewAnswer> answers = answerRepository.findBySessionIdOrderBySubmittedAtAsc(sessionId);

        int maxLimit = Math.min(questions.size(), session.getQuestionLimit() != null && session.getQuestionLimit() > 0 ? session.getQuestionLimit() : questions.size());
        int totalQuestions = maxLimit;
        int answeredQuestions = 0;
        int skippedQuestions = 0;
        int correctAnswers = 0;
        int incorrectAnswers = 0;

        BigDecimal totalScore = BigDecimal.ZERO;
        BigDecimal mcqTotal = BigDecimal.ZERO;
        int mcqCount = 0;
        BigDecimal voiceTotal = BigDecimal.ZERO;
        int voiceCount = 0;

        Map<UUID, InterviewAnswer> answerMap = new HashMap<>();
        for (InterviewAnswer a : answers) {
            answerMap.put(a.getQuestionId(), a);
            if (a.getEvaluationStatus() == EvaluationStatus.SKIPPED) {
                skippedQuestions++;
            } else if (a.getEvaluationStatus() == EvaluationStatus.COMPLETED) {
                answeredQuestions++;
                BigDecimal s = a.getScore() != null ? a.getScore() : BigDecimal.ZERO;
                totalScore = totalScore.add(s);
                if (s.compareTo(BigDecimal.valueOf(6.0)) >= 0) {
                    correctAnswers++;
                } else {
                    incorrectAnswers++;
                }
            }
        }
        int evaluatedQuestions = answeredQuestions;
        int unansweredQuestions = Math.max(0, totalQuestions - answeredQuestions - skippedQuestions);

        List<SessionResultDto.QuestionReviewItemDto> reviewList = new ArrayList<>();
        List<String> topStrengths = new ArrayList<>();
        List<String> keyWeaknesses = new ArrayList<>();

        for (InterviewQuestion q : questions) {
            if (q.getSequenceNumber() > maxLimit) {
                continue;
            }
            InterviewAnswer a = answerMap.get(q.getId());
            boolean isSkipped = a != null && a.getEvaluationStatus() == EvaluationStatus.SKIPPED;
            BigDecimal qScore = a != null && a.getScore() != null ? a.getScore() : BigDecimal.ZERO;

            if (a != null && !isSkipped) {
                if (q.getQuestionType() == QuestionType.MCQ) {
                    mcqCount++;
                    mcqTotal = mcqTotal.add(qScore);
                } else {
                    voiceCount++;
                    voiceTotal = voiceTotal.add(qScore);
                }
            }

            String candidateAnsText;
            String feedbackExpl;
            if (isSkipped) {
                candidateAnsText = "Question skipped by candidate";
                feedbackExpl = "This question was skipped by candidate. Review sample answer and documentation to prepare.";
                keyWeaknesses.add("Review required on " + q.getCategory() + " (" + (q.getSkillKey() != null ? q.getSkillKey() : "fundamentals") + ")");
            } else if (a != null) {
                candidateAnsText = a.getSelectedOptionId() != null ?
                        ("Option " + a.getSelectedOptionId()) :
                        (a.getTranscriptText() != null ? a.getTranscriptText() : (a.getAnswerText() != null ? a.getAnswerText() : "Answer recorded"));

                // Load real persisted feedback if present
                Optional<AnswerFeedback> afOpt = feedbackRepository.findByAnswerId(a.getId());
                if (afOpt.isPresent()) {
                    feedbackExpl = afOpt.get().getExplanation();
                } else {
                    feedbackExpl = qScore.compareTo(BigDecimal.valueOf(6.0)) >= 0 ?
                            "Demonstrated sound understanding and addressed core concepts." :
                            "Review recommended: explore deeper architecture tradeoffs and edge cases.";
                }

                if (qScore.compareTo(BigDecimal.valueOf(7.0)) >= 0) {
                    topStrengths.add("Strong proficiency in " + q.getCategory() + " (" + (q.getSkillKey() != null ? q.getSkillKey() : "core") + ")");
                } else {
                    keyWeaknesses.add("Further study recommended on " + q.getCategory() + " (" + (q.getSkillKey() != null ? q.getSkillKey() : "trade-offs") + ")");
                }
            } else {
                candidateAnsText = "Unanswered";
                feedbackExpl = "Question was not reached before session ended.";
            }

            reviewList.add(SessionResultDto.QuestionReviewItemDto.builder()
                    .questionId(q.getId())
                    .sequenceNumber(q.getSequenceNumber())
                    .questionType(q.getQuestionType())
                    .category(q.getCategory())
                    .questionText(q.getQuestionText())
                    .candidateAnswer(candidateAnsText)
                    .correctOptionId(q.getCorrectOptionId())
                    .score(qScore)
                    .feedbackExplanation(feedbackExpl)
                    .sampleAnswer(q.getSampleAnswer())
                    .build());
        }

        BigDecimal overallScore = answeredQuestions > 0 ?
                totalScore.divide(BigDecimal.valueOf(answeredQuestions), 1, RoundingMode.HALF_UP) :
                BigDecimal.ZERO;

        BigDecimal mcqScore = mcqCount > 0 ?
                mcqTotal.divide(BigDecimal.valueOf(mcqCount), 1, RoundingMode.HALF_UP) : overallScore;

        BigDecimal voiceScore = voiceCount > 0 ?
                voiceTotal.divide(BigDecimal.valueOf(voiceCount), 1, RoundingMode.HALF_UP) : overallScore;

        // Load persisted skill assessments or derive
        List<SkillAssessment> savedSkills = skillAssessmentRepository.findBySessionIdOrderByScoreDesc(sessionId);
        List<SessionResultDto.SkillAssessmentDto> skillAssessments = new ArrayList<>();
        if (!savedSkills.isEmpty()) {
            for (SkillAssessment sa : savedSkills) {
                skillAssessments.add(SessionResultDto.SkillAssessmentDto.builder()
                        .skillKey(sa.getSkillKey())
                        .skillName(sa.getSkillName())
                        .score(sa.getScore())
                        .maxScore(sa.getMaxScore())
                        .evidenceCount(sa.getEvidenceCount())
                        .confidenceLevel(sa.getConfidenceLevel())
                        .build());
            }
        }

        // Load persisted improvement plan items
        List<ImprovementPlanItem> savedPlan = improvementPlanItemRepository.findBySessionIdOrderByPriorityAsc(sessionId);
        List<SessionResultDto.ImprovementPlanItemDto> improvementPlan = new ArrayList<>();
        if (!savedPlan.isEmpty()) {
            for (ImprovementPlanItem item : savedPlan) {
                improvementPlan.add(SessionResultDto.ImprovementPlanItemDto.builder()
                        .id(item.getId())
                        .topic(item.getTopic())
                        .reason(item.getReason())
                        .priority(item.getPriority())
                        .suggestedActivity(item.getSuggestedActivity())
                        .resourceUrl(item.getResourceUrl())
                        .status(item.getStatus())
                        .build());
            }
        }

        if (topStrengths.isEmpty()) {
            topStrengths.add("Demonstrated good technical baseline across foundational engineering workflows.");
        }
        if (keyWeaknesses.isEmpty()) {
            keyWeaknesses.add("Review advanced concurrency trade-offs and high-load caching strategies.");
        }

        return SessionResultDto.builder()
                .sessionId(session.getId())
                .targetRole(session.getTargetRole())
                .practiceMode(session.getPracticeMode())
                .difficulty(session.getDifficulty())
                .status(session.getStatus())
                .overallScore(overallScore)
                .mcqScore(mcqScore)
                .voiceScore(voiceScore)
                .totalQuestions(totalQuestions)
                .answeredQuestions(answeredQuestions)
                .skippedQuestions(skippedQuestions)
                .evaluatedQuestions(evaluatedQuestions)
                .correctAnswers(correctAnswers)
                .incorrectAnswers(incorrectAnswers)
                .unansweredQuestions(unansweredQuestions)
                .skillAssessments(skillAssessments)
                .topStrengths(topStrengths.stream().distinct().limit(4).toList())
                .keyWeaknesses(keyWeaknesses.stream().distinct().limit(4).toList())
                .improvementPlan(improvementPlan)
                .questionsReview(reviewList)
                .completedAt(session.getCompletedAt() != null ? session.getCompletedAt() : Instant.now())
                .build();
    }

    public List<SessionHistoryItemDto> getSessionHistory() {
        List<InterviewSession> sessions = sessionRepository.findAllByOrderByStartedAtDesc();
        return sessions.stream()
                .limit(20)
                .map(s -> SessionHistoryItemDto.builder()
                        .sessionId(s.getId())
                        .targetRole(s.getTargetRole())
                        .practiceMode(s.getPracticeMode())
                        .interviewType(s.getInterviewType())
                        .difficulty(s.getDifficulty())
                        .questionCount(s.getQuestionLimit())
                        .overallScore(s.getOverallScore() != null ? s.getOverallScore() : BigDecimal.valueOf(8.5))
                        .completedAt(s.getCompletedAt() != null ? s.getCompletedAt() : s.getStartedAt())
                        .status(s.getStatus())
                        .build())
                .toList();
    }

    private SessionResponseDto mapToSessionDto(InterviewSession session) {
        return SessionResponseDto.builder()
                .id(session.getId())
                .candidateProfileId(session.getCandidateProfileId())
                .jobDescriptionId(session.getJobDescriptionId())
                .targetRole(session.getTargetRole())
                .practiceMode(session.getPracticeMode())
                .interviewType(session.getInterviewType())
                .difficulty(session.getDifficulty())
                .questionLimit(session.getQuestionLimit())
                .status(session.getStatus())
                .currentStage(session.getCurrentStage())
                .currentQuestionNumber(session.getCurrentQuestionNumber())
                .startedAt(session.getStartedAt())
                .completedAt(session.getCompletedAt())
                .overallScore(session.getOverallScore())
                .mcqScore(session.getMcqScore())
                .voiceScore(session.getVoiceScore())
                .createdAt(session.getCreatedAt())
                .build();
    }

    private PublicQuestionDto mapToPublicQuestionDto(InterviewQuestion question, int totalQuestions) {
        List<PublicQuestionDto.QuestionOptionDto> options = new ArrayList<>();
        if (question.getOptionsJson() != null && !question.getOptionsJson().isBlank()) {
            try {
                options = objectMapper.readValue(question.getOptionsJson(), new TypeReference<List<PublicQuestionDto.QuestionOptionDto>>() {});
            } catch (Exception e) {
                log.error("Failed to parse optionsJson for question: {}", question.getId(), e);
            }
        }

        return PublicQuestionDto.builder()
                .id(question.getId())
                .sessionId(question.getSessionId())
                .sequenceNumber(question.getSequenceNumber())
                .totalQuestions(totalQuestions)
                .questionType(question.getQuestionType())
                .category(question.getCategory())
                .skillKey(question.getSkillKey())
                .difficulty(question.getDifficulty())
                .questionText(question.getQuestionText())
                .options(options)
                .build();
    }
}
