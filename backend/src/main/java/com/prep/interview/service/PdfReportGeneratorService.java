package com.prep.interview.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lowagie.text.*;
import com.lowagie.text.pdf.*;
import com.prep.interview.dto.response.PublicQuestionDto;
import com.prep.interview.dto.response.SessionResultDto;
import com.prep.interview.entity.*;
import com.prep.interview.enums.*;
import com.prep.interview.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;

@Service
public class PdfReportGeneratorService {

    private static final Logger log = LoggerFactory.getLogger(PdfReportGeneratorService.class);

    private final InterviewSessionRepository sessionRepository;
    private final InterviewQuestionRepository questionRepository;
    private final InterviewAnswerRepository answerRepository;
    private final AnswerFeedbackRepository feedbackRepository;
    private final CandidateProfileRepository profileRepository;
    private final SkillAssessmentRepository skillAssessmentRepository;
    private final ImprovementPlanItemRepository improvementPlanItemRepository;
    private final ObjectMapper objectMapper = new ObjectMapper();

    // Visual Palette
    private static final Color NAVY_DARK = new Color(15, 23, 42);      // #0f172a
    private static final Color NAVY_SLATE = new Color(30, 41, 59);     // #1e293b
    private static final Color TEAL_PRIMARY = new Color(13, 148, 136);  // #0d9488
    private static final Color TEAL_LIGHT = new Color(240, 253, 250);   // #f0fdfa
    private static final Color EMERALD = new Color(16, 185, 129);      // #10b981
    private static final Color EMERALD_BG = new Color(236, 253, 245);  // #ecfdf5
    private static final Color ROSE = new Color(225, 29, 72);          // #e11d48
    private static final Color ROSE_BG = new Color(255, 241, 242);     // #fff1f2
    private static final Color AMBER = new Color(217, 119, 6);         // #d97706
    private static final Color AMBER_BG = new Color(254, 243, 199);    // #fef3c7
    private static final Color SLATE_TEXT = new Color(51, 65, 85);     // #334155
    private static final Color MUTED_TEXT = new Color(100, 116, 139);   // #64748b
    private static final Color BORDER_GRAY = new Color(226, 232, 240); // #e2e8f0
    private static final Color BG_LIGHT = new Color(248, 250, 252);    // #f8fafc
    private static final Color BG_CARD = new Color(241, 245, 249);     // #f1f5f9

    // Standard Clean Fonts
    private final Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 22, NAVY_DARK);
    private final Font h1Font = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 15, NAVY_DARK);
    private final Font h2Font = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12, NAVY_SLATE);
    private final Font boldBody = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, NAVY_SLATE);
    private final Font bodyFont = FontFactory.getFont(FontFactory.HELVETICA, 10, SLATE_TEXT);
    private final Font bodyMuted = FontFactory.getFont(FontFactory.HELVETICA, 9, MUTED_TEXT);
    private final Font smallMuted = FontFactory.getFont(FontFactory.HELVETICA, 8, MUTED_TEXT);
    private final Font codeFont = FontFactory.getFont(FontFactory.COURIER, 9, NAVY_SLATE);

    public PdfReportGeneratorService(
            InterviewSessionRepository sessionRepository,
            InterviewQuestionRepository questionRepository,
            InterviewAnswerRepository answerRepository,
            AnswerFeedbackRepository feedbackRepository,
            CandidateProfileRepository profileRepository,
            SkillAssessmentRepository skillAssessmentRepository,
            ImprovementPlanItemRepository improvementPlanItemRepository) {
        this.sessionRepository = sessionRepository;
        this.questionRepository = questionRepository;
        this.answerRepository = answerRepository;
        this.feedbackRepository = feedbackRepository;
        this.profileRepository = profileRepository;
        this.skillAssessmentRepository = skillAssessmentRepository;
        this.improvementPlanItemRepository = improvementPlanItemRepository;
    }

    public byte[] generateSessionReportPdf(UUID sessionId) {
        log.info("Generating high-fidelity 9-section PDF report for session: {}", sessionId);

        InterviewSession session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new IllegalArgumentException("Session not found: " + sessionId));

        CandidateProfile profile = profileRepository.findById(session.getCandidateProfileId())
                .orElse(null);

        List<InterviewQuestion> questions = questionRepository.findBySessionIdOrderBySequenceNumberAsc(sessionId);
        List<InterviewAnswer> answers = answerRepository.findBySessionIdOrderBySubmittedAtAsc(sessionId);

        // Map answers by question ID
        Map<UUID, InterviewAnswer> answerMap = new HashMap<>();
        Map<UUID, AnswerFeedback> feedbackMap = new HashMap<>();

        for (InterviewAnswer a : answers) {
            answerMap.put(a.getQuestionId(), a);
            feedbackRepository.findByAnswerId(a.getId()).ifPresent(fb -> feedbackMap.put(a.getQuestionId(), fb));
        }

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        Document document = new Document(PageSize.A4, 36, 36, 42, 42); // 0.5 inch margins

        try {
            PdfWriter writer = PdfWriter.getInstance(document, baos);
            HeaderFooterPageEvent event = new HeaderFooterPageEvent();
            writer.setPageEvent(event);

            document.open();

            // SECTION 1: Cover and Interview Summary
            addSection1CoverAndSummary(document, session, profile, questions, answers);

            // SECTION 2: Performance Overview
            addSection2PerformanceOverview(document, session, questions, answers);

            // SECTION 3: Detailed Question-by-Question Analysis
            addSection3QuestionAnalysis(document, questions, answerMap, feedbackMap);

            // SECTION 4: Questions the Candidate Struggled With
            addSection4StruggledQuestions(document, questions, answerMap, feedbackMap);

            // SECTION 5: Topic-wise Performance Analysis
            addSection5TopicPerformance(document, sessionId, questions, answerMap);

            // SECTION 6: Strengths and Weaknesses
            addSection6StrengthsAndWeaknesses(document, questions, answerMap, feedbackMap);

            // SECTION 7: Recommended Solutions and Learning Roadmap
            addSection7LearningRoadmap(document, sessionId, questions, answerMap);

            // SECTION 8: Personalized Next Interview Plan
            addSection8NextInterviewPlan(document, session, questions, answerMap);

            // SECTION 9: Final Assessment
            addSection9FinalAssessment(document, session, profile, questions, answers);

            document.close();
            log.info("Successfully generated PDF report of {} bytes for session: {}", baos.size(), sessionId);
            return baos.toByteArray();

        } catch (Exception e) {
            log.error("Error creating PDF report for session {}: {}", sessionId, e.getMessage(), e);
            throw new RuntimeException("Failed to generate PDF interview report: " + e.getMessage(), e);
        }
    }

    // ---------------------------------------------------------------------------------------------
    // SECTION 1: Cover & Interview Summary
    // ---------------------------------------------------------------------------------------------
    private void addSection1CoverAndSummary(Document doc, InterviewSession session, CandidateProfile profile,
                                            List<InterviewQuestion> questions, List<InterviewAnswer> answers) throws DocumentException {
        // Branding Banner Table
        PdfPTable banner = new PdfPTable(2);
        banner.setWidthPercentage(100);
        banner.setWidths(new float[]{65, 35});
        banner.setSpacingAfter(14);

        PdfPCell leftBrand = new PdfPCell();
        leftBrand.setBorder(Rectangle.NO_BORDER);
        Paragraph brandTitle = new Paragraph("PREPPULSE AI", FontFactory.getFont(FontFactory.HELVETICA_BOLD, 14, TEAL_PRIMARY));
        Paragraph docTitle = new Paragraph("Technical Interview Assessment Report", titleFont);
        docTitle.setSpacingBefore(2);
        Paragraph docSubtitle = new Paragraph("Evidence-Based Candidate Readiness & Comprehensive Competency Analysis", bodyMuted);
        leftBrand.addElement(brandTitle);
        leftBrand.addElement(docTitle);
        leftBrand.addElement(docSubtitle);

        PdfPCell rightBrand = new PdfPCell();
        rightBrand.setBorder(Rectangle.NO_BORDER);
        rightBrand.setHorizontalAlignment(Element.ALIGN_RIGHT);
        Paragraph sessionTag = new Paragraph("SESSION REPORT", FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, MUTED_TEXT));
        sessionTag.setAlignment(Element.ALIGN_RIGHT);
        Paragraph sessId = new Paragraph(session.getId().toString().substring(0, 18) + "...", codeFont);
        sessId.setAlignment(Element.ALIGN_RIGHT);
        Paragraph statusBadge = new Paragraph("COMPLETED", FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, EMERALD));
        statusBadge.setAlignment(Element.ALIGN_RIGHT);
        rightBrand.addElement(sessionTag);
        rightBrand.addElement(sessId);
        rightBrand.addElement(statusBadge);

        banner.addCell(leftBrand);
        banner.addCell(rightBrand);
        doc.add(banner);

        // Divider
        addHorizontalDivider(doc, TEAL_PRIMARY, 2f);

        // Metadata Key-Value Grid Table
        PdfPTable metaTable = new PdfPTable(4);
        metaTable.setWidthPercentage(100);
        metaTable.setWidths(new float[]{25, 25, 25, 25});
        metaTable.setSpacingBefore(10);
        metaTable.setSpacingAfter(16);

        String candName = profile != null && profile.getFullName() != null ? profile.getFullName() : "Candidate";
        String targetRole = session.getTargetRole() != null ? session.getTargetRole() : "Software Engineer";
        String completedTime = session.getCompletedAt() != null ?
                DateTimeFormatter.ofPattern("MMM dd, yyyy HH:mm z").withZone(ZoneId.systemDefault()).format(session.getCompletedAt()) :
                DateTimeFormatter.ofPattern("MMM dd, yyyy").withZone(ZoneId.systemDefault()).format(session.getStartedAt());

        int totalQ = session.getQuestionLimit() != null ? session.getQuestionLimit() : questions.size();
        int answeredCount = 0;
        int skippedCount = 0;
        for (InterviewAnswer a : answers) {
            if (a.getEvaluationStatus() == EvaluationStatus.SKIPPED) skippedCount++;
            else if (a.getEvaluationStatus() == EvaluationStatus.COMPLETED) answeredCount++;
        }
        int completionPct = totalQ > 0 ? (int) Math.round(((double) (answeredCount + skippedCount) / totalQ) * 100) : 100;

        addMetaBox(metaTable, "CANDIDATE NAME", candName);
        addMetaBox(metaTable, "TARGET ROLE", targetRole);
        addMetaBox(metaTable, "PRACTICE MODE", session.getPracticeMode().name());
        addMetaBox(metaTable, "DIFFICULTY LEVEL", session.getDifficulty().name());

        addMetaBox(metaTable, "ASSESSMENT DATE", completedTime);
        addMetaBox(metaTable, "QUESTIONS CONFIGURED", String.valueOf(totalQ));
        addMetaBox(metaTable, "ANSWERED / SKIPPED", answeredCount + " / " + skippedCount);
        addMetaBox(metaTable, "COMPLETION RATE", completionPct + "%");

        doc.add(metaTable);
    }

    // ---------------------------------------------------------------------------------------------
    // SECTION 2: Performance Overview
    // ---------------------------------------------------------------------------------------------
    private void addSection2PerformanceOverview(Document doc, InterviewSession session,
                                                List<InterviewQuestion> questions, List<InterviewAnswer> answers) throws DocumentException {
        addSectionHeader(doc, "Section 1 — Executive Performance Overview");

        int totalQ = session.getQuestionLimit() != null ? session.getQuestionLimit() : questions.size();
        int correctCount = 0;
        int incorrectCount = 0;
        int skippedCount = 0;
        BigDecimal totalScore = BigDecimal.ZERO;
        int scoredCount = 0;

        for (InterviewAnswer a : answers) {
            if (a.getEvaluationStatus() == EvaluationStatus.SKIPPED) {
                skippedCount++;
            } else if (a.getEvaluationStatus() == EvaluationStatus.COMPLETED) {
                scoredCount++;
                BigDecimal s = a.getScore() != null ? a.getScore() : BigDecimal.ZERO;
                totalScore = totalScore.add(s);
                if (s.compareTo(BigDecimal.valueOf(6.0)) >= 0) {
                    correctCount++;
                } else {
                    incorrectCount++;
                }
            }
        }

        BigDecimal overall100 = session.getOverallScore() != null ?
                session.getOverallScore().multiply(BigDecimal.TEN) :
                (scoredCount > 0 ? totalScore.divide(BigDecimal.valueOf(scoredCount), 1, RoundingMode.HALF_UP).multiply(BigDecimal.TEN) : BigDecimal.ZERO);

        // 4-Card Metric Grid
        PdfPTable scoreGrid = new PdfPTable(4);
        scoreGrid.setWidthPercentage(100);
        scoreGrid.setWidths(new float[]{25, 25, 25, 25});
        scoreGrid.setSpacingBefore(8);
        scoreGrid.setSpacingAfter(14);

        addMetricCard(scoreGrid, "OVERALL SCORE", overall100.intValue() + "/100", TEAL_PRIMARY, TEAL_LIGHT);

        String mcqVal = session.getMcqScore() != null ? session.getMcqScore().multiply(BigDecimal.TEN).intValue() + "/100" :
                (session.getPracticeMode() == PracticeMode.VOICE ? "N/A (Voice Only)" : "—");
        addMetricCard(scoreGrid, "MCQ SCORE", mcqVal, NAVY_SLATE, BG_CARD);

        String voiceVal = session.getVoiceScore() != null ? session.getVoiceScore().multiply(BigDecimal.TEN).intValue() + "/100" :
                (session.getPracticeMode() == PracticeMode.MCQ ? "N/A (MCQ Only)" : "—");
        addMetricCard(scoreGrid, "VOICE / ORAL SCORE", voiceVal, NAVY_SLATE, BG_CARD);

        addMetricCard(scoreGrid, "ACCURACY BREAKDOWN", correctCount + " Correct / " + incorrectCount + " Missed",
                correctCount >= incorrectCount ? EMERALD : ROSE,
                correctCount >= incorrectCount ? EMERALD_BG : ROSE_BG);

        doc.add(scoreGrid);

        // Competency tier summary banner
        String tier;
        String tierDesc;
        Color tierColor;
        Color tierBg;
        if (overall100.compareTo(BigDecimal.valueOf(80)) >= 0) {
            tier = "ADVANCED MASTERY — STRONG HIRE READY";
            tierDesc = "Candidate demonstrated deep architectural comprehension, concise technical trade-off reasoning, and authoritative project grounding.";
            tierColor = EMERALD;
            tierBg = EMERALD_BG;
        } else if (overall100.compareTo(BigDecimal.valueOf(60)) >= 0) {
            tier = "PROFICIENT — COMPETENT WITH MINOR GAPS";
            tierDesc = "Candidate possesses solid foundational skills across core stacks. Minor gaps identified in distributed nuances or transaction edge cases.";
            tierColor = TEAL_PRIMARY;
            tierBg = TEAL_LIGHT;
        } else {
            tier = "NEEDS TARGETED REVISION";
            tierDesc = "Candidate requires focused study on fundamental engineering patterns and project architecture before final round evaluation.";
            tierColor = AMBER;
            tierBg = AMBER_BG;
        }

        PdfPTable tierTable = new PdfPTable(1);
        tierTable.setWidthPercentage(100);
        tierTable.setSpacingAfter(18);

        PdfPCell tierCell = new PdfPCell();
        tierCell.setBackgroundColor(tierBg);
        tierCell.setBorderColor(tierColor);
        tierCell.setBorderWidth(1f);
        tierCell.setPadding(10);

        Paragraph tTitle = new Paragraph("ASSESSMENT VERDICT: " + tier, FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, tierColor));
        Paragraph tDesc = new Paragraph(tierDesc, bodyFont);
        tDesc.setSpacingBefore(3);
        tierCell.addElement(tTitle);
        tierCell.addElement(tDesc);
        tierTable.addCell(tierCell);
        doc.add(tierTable);
    }

    // ---------------------------------------------------------------------------------------------
    // SECTION 3: Detailed Question-by-Question Analysis
    // ---------------------------------------------------------------------------------------------
    private void addSection3QuestionAnalysis(Document doc, List<InterviewQuestion> questions,
                                             Map<UUID, InterviewAnswer> answerMap,
                                             Map<UUID, AnswerFeedback> feedbackMap) throws DocumentException {
        doc.newPage(); // Clean page break for detailed question-by-question review
        addSectionHeader(doc, "Section 2 — Comprehensive Question-by-Question Rubric Analysis");

        Paragraph intro = new Paragraph("Detailed evaluation of every question presented during the session, comparing submitted answers or transcribed responses against authoritative benchmark criteria, rubric dimensions, and exemplary technical solutions.", bodyFont);
        intro.setSpacingAfter(12);
        doc.add(intro);

        for (InterviewQuestion q : questions) {
            InterviewAnswer ans = answerMap.get(q.getId());
            AnswerFeedback fb = feedbackMap.get(q.getId());
            boolean isSkipped = ans != null && ans.getEvaluationStatus() == EvaluationStatus.SKIPPED;
            BigDecimal score = ans != null && ans.getScore() != null ? ans.getScore() : BigDecimal.ZERO;
            boolean isCorrect = score.compareTo(BigDecimal.valueOf(6.0)) >= 0;

            PdfPTable qCard = new PdfPTable(1);
            qCard.setWidthPercentage(100);
            qCard.setSpacingAfter(14);
            qCard.setKeepTogether(true); // Prevent broken question blocks

            PdfPCell cardCell = new PdfPCell();
            cardCell.setBackgroundColor(BG_LIGHT);
            cardCell.setBorderColor(BORDER_GRAY);
            cardCell.setBorderWidth(1f);
            cardCell.setPadding(10);

            // Header line: Question # | Category | Mode | Score
            PdfPTable topBar = new PdfPTable(3);
            topBar.setWidthPercentage(100);
            topBar.setWidths(new float[]{60, 20, 20});

            PdfPCell qTitleCell = new PdfPCell();
            qTitleCell.setBorder(Rectangle.NO_BORDER);
            Paragraph qHead = new Paragraph("Question " + q.getSequenceNumber() + ": " +
                    (q.getCategory() != null ? q.getCategory() : "Technical Assessment"), h2Font);
            qTitleCell.addElement(qHead);

            PdfPCell typeCell = new PdfPCell();
            typeCell.setBorder(Rectangle.NO_BORDER);
            Paragraph tBadge = new Paragraph(q.getQuestionType().name() + " (" + q.getDifficulty() + ")", FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, MUTED_TEXT));
            tBadge.setAlignment(Element.ALIGN_CENTER);
            typeCell.addElement(tBadge);

            PdfPCell scoreCell = new PdfPCell();
            scoreCell.setBorder(Rectangle.NO_BORDER);
            scoreCell.setHorizontalAlignment(Element.ALIGN_RIGHT);
            Color sColor = isSkipped ? AMBER : (isCorrect ? EMERALD : ROSE);
            String sText = isSkipped ? "SKIPPED (0/10)" : score.setScale(1, RoundingMode.HALF_UP) + " / 10.0";
            Paragraph sBadge = new Paragraph(sText, FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, sColor));
            sBadge.setAlignment(Element.ALIGN_RIGHT);
            scoreCell.addElement(sBadge);

            topBar.addCell(qTitleCell);
            topBar.addCell(typeCell);
            topBar.addCell(scoreCell);
            cardCell.addElement(topBar);

            // Tested Skill
            if (q.getSkillKey() != null && !q.getSkillKey().isBlank()) {
                Paragraph skillP = new Paragraph("Tested Skill / Focus: " + q.getSkillKey(), smallMuted);
                skillP.setSpacingBefore(2);
                skillP.setSpacingAfter(6);
                cardCell.addElement(skillP);
            }

            // Actual Question Text
            Paragraph qTextP = new Paragraph(q.getQuestionText(), FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, NAVY_DARK));
            qTextP.setSpacingAfter(8);
            cardCell.addElement(qTextP);

            // If MCQ: Show options with indicators
            if (q.getQuestionType() == QuestionType.MCQ && q.getOptionsJson() != null && !q.getOptionsJson().isBlank()) {
                try {
                    List<PublicQuestionDto.QuestionOptionDto> options = objectMapper.readValue(
                            q.getOptionsJson(), new TypeReference<List<PublicQuestionDto.QuestionOptionDto>>() {});
                    PdfPTable optTable = new PdfPTable(1);
                    optTable.setWidthPercentage(100);
                    optTable.setSpacingAfter(6);

                    String selectedOpt = ans != null ? ans.getSelectedOptionId() : null;
                    String correctOpt = q.getCorrectOptionId();

                    for (var opt : options) {
                        PdfPCell optCell = new PdfPCell();
                        boolean isSelected = opt.getId().equalsIgnoreCase(selectedOpt);
                        boolean isRight = opt.getId().equalsIgnoreCase(correctOpt);

                        if (isRight) {
                            optCell.setBackgroundColor(EMERALD_BG);
                            optCell.setBorderColor(EMERALD);
                        } else if (isSelected && !isRight) {
                            optCell.setBackgroundColor(ROSE_BG);
                            optCell.setBorderColor(ROSE);
                        } else {
                            optCell.setBackgroundColor(Color.WHITE);
                            optCell.setBorderColor(BORDER_GRAY);
                        }
                        optCell.setPadding(4);

                        String prefix = "[" + opt.getId() + "] " + (isRight ? "✓ (Correct) " : (isSelected ? "✗ (Selected) " : ""));
                        Paragraph optP = new Paragraph(prefix + opt.getText(),
                                FontFactory.getFont(FontFactory.HELVETICA, 9, (isRight ? EMERALD : (isSelected ? ROSE : SLATE_TEXT))));
                        optCell.addElement(optP);
                        optTable.addCell(optCell);
                    }
                    cardCell.addElement(optTable);
                } catch (Exception e) {
                    log.warn("Could not render options for Q {}: {}", q.getId(), e.getMessage());
                }
            }

            // Candidate's submitted response
            cardCell.addElement(new Paragraph("Candidate's Submitted Answer / Transcript:", boldBody));
            String candText = "Question was skipped by candidate without submission.";
            if (!isSkipped && ans != null) {
                if (ans.getSelectedOptionId() != null) {
                    candText = "Selected Option " + ans.getSelectedOptionId();
                } else if (ans.getTranscriptText() != null && !ans.getTranscriptText().isBlank()) {
                    candText = ans.getTranscriptText();
                } else if (ans.getAnswerText() != null && !ans.getAnswerText().isBlank()) {
                    candText = ans.getAnswerText();
                }
            }
            Paragraph candP = new Paragraph(candText, isSkipped ? bodyMuted : bodyFont);
            candP.setSpacingAfter(6);
            cardCell.addElement(candP);

            // Benchmark expected answer / key concepts
            cardCell.addElement(new Paragraph("Benchmark Expected Solution & Concepts:", boldBody));
            String sampleAns = q.getSampleAnswer() != null ? q.getSampleAnswer() : "Clear technical analysis addressing scalability and tradeoffs.";
            Paragraph sampleP = new Paragraph(sampleAns, bodyFont);
            sampleP.setSpacingAfter(6);
            cardCell.addElement(sampleP);

            // Detailed Feedback & Rubric
            if (fb != null) {
                cardCell.addElement(new Paragraph("Detailed Evaluation Rubric:", boldBody));

                // Strengths
                List<String> strengths = parseJsonStringList(fb.getStrengthsJson());
                if (!strengths.isEmpty()) {
                    Paragraph stHead = new Paragraph("• Demonstrated Strengths: " + String.join("; ", strengths),
                            FontFactory.getFont(FontFactory.HELVETICA, 9, EMERALD));
                    cardCell.addElement(stHead);
                }

                // Missing Concepts
                List<String> missing = parseJsonStringList(fb.getMissingConceptsJson());
                if (!missing.isEmpty()) {
                    Paragraph msHead = new Paragraph("• Missing Concepts / Flaws: " + String.join("; ", missing),
                            FontFactory.getFont(FontFactory.HELVETICA, 9, ROSE));
                    cardCell.addElement(msHead);
                }

                // Explanation
                if (fb.getExplanation() != null && !fb.getExplanation().isBlank()) {
                    Paragraph expP = new Paragraph("• Examiner Explanation: " + fb.getExplanation(), bodyFont);
                    expP.setSpacingBefore(2);
                    cardCell.addElement(expP);
                }

                // Suggested Improved Response
                if (fb.getImprovedAnswer() != null && !fb.getImprovedAnswer().isBlank()) {
                    Paragraph impP = new Paragraph("• Exemplary Model Response: " + fb.getImprovedAnswer(),
                            FontFactory.getFont(FontFactory.HELVETICA_OBLIQUE, 9, TEAL_PRIMARY));
                    impP.setSpacingBefore(2);
                    cardCell.addElement(impP);
                }
            } else if (isSkipped) {
                Paragraph skipExpl = new Paragraph("• Examiner Explanation: Candidate elected to skip this question. Zero credit assigned. Topic recommended for immediate revision.", bodyMuted);
                cardCell.addElement(skipExpl);
            }

            qCard.addCell(cardCell);
            doc.add(qCard);
        }
    }

    // ---------------------------------------------------------------------------------------------
    // SECTION 4: Questions the Candidate Struggled With
    // ---------------------------------------------------------------------------------------------
    private void addSection4StruggledQuestions(Document doc, List<InterviewQuestion> questions,
                                               Map<UUID, InterviewAnswer> answerMap,
                                               Map<UUID, AnswerFeedback> feedbackMap) throws DocumentException {
        doc.newPage();
        addSectionHeader(doc, "Section 3 — Targeted Analysis: Questions Candidate Struggled With");

        List<InterviewQuestion> struggled = new ArrayList<>();
        for (InterviewQuestion q : questions) {
            InterviewAnswer ans = answerMap.get(q.getId());
            boolean isSkipped = ans != null && ans.getEvaluationStatus() == EvaluationStatus.SKIPPED;
            BigDecimal s = ans != null && ans.getScore() != null ? ans.getScore() : BigDecimal.ZERO;
            if (isSkipped || s.compareTo(BigDecimal.valueOf(6.0)) < 0) {
                struggled.add(q);
            }
        }

        if (struggled.isEmpty()) {
            PdfPTable perfectTable = new PdfPTable(1);
            perfectTable.setWidthPercentage(100);
            perfectTable.setSpacingBefore(8);

            PdfPCell cell = new PdfPCell();
            cell.setBackgroundColor(EMERALD_BG);
            cell.setBorderColor(EMERALD);
            cell.setPadding(12);

            Paragraph p1 = new Paragraph("Exceptional Performance — Zero Struggled Questions", FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12, EMERALD));
            Paragraph p2 = new Paragraph("The candidate successfully answered all configured questions with scores meeting or exceeding proficient thresholds (>= 60%). No critical knowledge deficiencies were detected.", bodyFont);
            p2.setSpacingBefore(4);
            cell.addElement(p1);
            cell.addElement(p2);
            perfectTable.addCell(cell);
            doc.add(perfectTable);
            return;
        }

        Paragraph desc = new Paragraph("The following questions were identified as requiring immediate attention due to incorrect MCQ selections, low verbal rubric scoring (< 6.0/10), or question skipping.", bodyFont);
        desc.setSpacingAfter(10);
        doc.add(desc);

        for (InterviewQuestion q : struggled) {
            InterviewAnswer ans = answerMap.get(q.getId());
            AnswerFeedback fb = feedbackMap.get(q.getId());
            boolean isSkipped = ans != null && ans.getEvaluationStatus() == EvaluationStatus.SKIPPED;
            BigDecimal score = ans != null && ans.getScore() != null ? ans.getScore() : BigDecimal.ZERO;

            PdfPTable sCard = new PdfPTable(1);
            sCard.setWidthPercentage(100);
            sCard.setSpacingAfter(10);
            sCard.setKeepTogether(true);

            PdfPCell c = new PdfPCell();
            c.setBackgroundColor(ROSE_BG);
            c.setBorderColor(ROSE);
            c.setBorderWidth(1f);
            c.setPadding(8);

            String statusLabel = isSkipped ? "SKIPPED" : "SCORE: " + score.setScale(1, RoundingMode.HALF_UP) + " / 10.0";
            Paragraph title = new Paragraph("Question " + q.getSequenceNumber() + " [" + q.getCategory() + "] — " + statusLabel,
                    FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, ROSE));
            Paragraph qTxt = new Paragraph(q.getQuestionText(), FontFactory.getFont(FontFactory.HELVETICA, 10, NAVY_DARK));
            qTxt.setSpacingBefore(3);

            String rootCause = isSkipped ?
                    "Root Cause: Topic was bypassed by candidate, signaling low recall or unfamiliarity with the tested pattern." :
                    (fb != null && fb.getExplanation() != null ? "Root Cause: " + fb.getExplanation() : "Root Cause: Flawed conceptual reasoning on trade-offs.");
            Paragraph causeP = new Paragraph(rootCause, FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, SLATE_TEXT));
            causeP.setSpacingBefore(3);

            Paragraph remedy = new Paragraph("Remediation: Review foundational docs on " +
                    (q.getSkillKey() != null ? q.getSkillKey() : "this architecture") + ". Expected Solution: " +
                    (q.getSampleAnswer() != null ? q.getSampleAnswer() : "Refer to official documentation."),
                    FontFactory.getFont(FontFactory.HELVETICA_OBLIQUE, 9, TEAL_PRIMARY));
            remedy.setSpacingBefore(3);

            c.addElement(title);
            c.addElement(qTxt);
            c.addElement(causeP);
            c.addElement(remedy);
            sCard.addCell(c);
            doc.add(sCard);
        }
    }

    // ---------------------------------------------------------------------------------------------
    // SECTION 5: Topic-wise Performance Analysis
    // ---------------------------------------------------------------------------------------------
    private void addSection5TopicPerformance(Document doc, UUID sessionId, List<InterviewQuestion> questions,
                                             Map<UUID, InterviewAnswer> answerMap) throws DocumentException {
        addSectionHeader(doc, "Section 4 — Topic-wise Performance Breakdown");

        // Group scores by category
        Map<String, List<BigDecimal>> topicScores = new LinkedHashMap<>();
        for (InterviewQuestion q : questions) {
            String cat = q.getCategory() != null ? q.getCategory() : "General";
            InterviewAnswer a = answerMap.get(q.getId());
            BigDecimal s = a != null && a.getScore() != null ? a.getScore() : BigDecimal.ZERO;
            topicScores.computeIfAbsent(cat, k -> new ArrayList<>()).add(s);
        }

        PdfPTable table = new PdfPTable(5);
        table.setWidthPercentage(100);
        table.setWidths(new float[]{35, 15, 15, 20, 15});
        table.setSpacingBefore(8);
        table.setSpacingAfter(16);

        addTableHeaderCell(table, "Technical Topic");
        addTableHeaderCell(table, "Questions");
        addTableHeaderCell(table, "Avg Score");
        addTableHeaderCell(table, "Competency Status");
        addTableHeaderCell(table, "Confidence");

        for (Map.Entry<String, List<BigDecimal>> entry : topicScores.entrySet()) {
            String topic = entry.getKey();
            int count = entry.getValue().size();
            BigDecimal avg = entry.getValue().stream()
                    .reduce(BigDecimal.ZERO, BigDecimal::add)
                    .divide(BigDecimal.valueOf(count), 1, RoundingMode.HALF_UP);

            boolean isStrong = avg.compareTo(BigDecimal.valueOf(7.0)) >= 0;
            String status = isStrong ? "Proficient" : (avg.compareTo(BigDecimal.valueOf(5.0)) >= 0 ? "Needs Review" : "Critical Gap");
            Color statusColor = isStrong ? EMERALD : (avg.compareTo(BigDecimal.valueOf(5.0)) >= 0 ? AMBER : ROSE);

            addTableCell(table, topic, false, SLATE_TEXT);
            addTableCell(table, String.valueOf(count), true, SLATE_TEXT);
            addTableCell(table, avg.setScale(1, RoundingMode.HALF_UP) + " / 10", true, SLATE_TEXT);
            addTableCell(table, status, true, statusColor);
            addTableCell(table, count >= 2 ? "HIGH" : "MEDIUM", true, MUTED_TEXT);
        }

        doc.add(table);
    }

    // ---------------------------------------------------------------------------------------------
    // SECTION 6: Strengths and Weaknesses Summary
    // ---------------------------------------------------------------------------------------------
    private void addSection6StrengthsAndWeaknesses(Document doc, List<InterviewQuestion> questions,
                                                  Map<UUID, InterviewAnswer> answerMap,
                                                  Map<UUID, AnswerFeedback> feedbackMap) throws DocumentException {
        addSectionHeader(doc, "Section 5 — Key Technical Strengths & Priority Growth Areas");

        PdfPTable grid = new PdfPTable(2);
        grid.setWidthPercentage(100);
        grid.setWidths(new float[]{50, 50});
        grid.setSpacingBefore(8);
        grid.setSpacingAfter(16);

        // Strengths Column
        PdfPCell strCell = new PdfPCell();
        strCell.setBackgroundColor(EMERALD_BG);
        strCell.setBorderColor(EMERALD);
        strCell.setPadding(10);

        Paragraph strTitle = new Paragraph("Key Technical Strengths", FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, EMERALD));
        strCell.addElement(strTitle);

        List<String> strongPoints = new ArrayList<>();
        for (InterviewQuestion q : questions) {
            InterviewAnswer a = answerMap.get(q.getId());
            if (a != null && a.getScore() != null && a.getScore().compareTo(BigDecimal.valueOf(7.0)) >= 0) {
                strongPoints.add("Sound technical mastery demonstrated in " + q.getCategory() + " (" + q.getSkillKey() + ")");
            }
        }
        if (strongPoints.isEmpty()) {
            strongPoints.add("Demonstrated commitment to complete rigorous multi-stage interview assessment.");
        }

        for (String sp : strongPoints.stream().distinct().limit(4).toList()) {
            Paragraph p = new Paragraph("✓ " + sp, FontFactory.getFont(FontFactory.HELVETICA, 9, NAVY_DARK));
            p.setSpacingBefore(4);
            strCell.addElement(p);
        }

        // Weaknesses Column
        PdfPCell weakCell = new PdfPCell();
        weakCell.setBackgroundColor(ROSE_BG);
        weakCell.setBorderColor(ROSE);
        weakCell.setPadding(10);

        Paragraph weakTitle = new Paragraph("Priority Growth Areas", FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, ROSE));
        weakCell.addElement(weakTitle);

        List<String> weakPoints = new ArrayList<>();
        for (InterviewQuestion q : questions) {
            InterviewAnswer a = answerMap.get(q.getId());
            boolean isSkipped = a != null && a.getEvaluationStatus() == EvaluationStatus.SKIPPED;
            BigDecimal s = a != null && a.getScore() != null ? a.getScore() : BigDecimal.ZERO;
            if (isSkipped || s.compareTo(BigDecimal.valueOf(6.0)) < 0) {
                weakPoints.add("Deep dive required in " + q.getCategory() + " (" + q.getSkillKey() + ")");
            }
        }
        if (weakPoints.isEmpty()) {
            weakPoints.add("Explore higher-order distributed architectures and latency micro-benchmarks.");
        }

        for (String wp : weakPoints.stream().distinct().limit(4).toList()) {
            Paragraph p = new Paragraph("⚠ " + wp, FontFactory.getFont(FontFactory.HELVETICA, 9, NAVY_DARK));
            p.setSpacingBefore(4);
            weakCell.addElement(p);
        }

        grid.addCell(strCell);
        grid.addCell(weakCell);
        doc.add(grid);
    }

    // ---------------------------------------------------------------------------------------------
    // SECTION 7: Recommended Solutions and Learning Roadmap
    // ---------------------------------------------------------------------------------------------
    private void addSection7LearningRoadmap(Document doc, UUID sessionId, List<InterviewQuestion> questions,
                                           Map<UUID, InterviewAnswer> answerMap) throws DocumentException {
        doc.newPage();
        addSectionHeader(doc, "Section 6 — Actionable Learning Roadmap & Official Resources");

        Paragraph desc = new Paragraph("Curated, evidence-driven study roadmap designed to bridge detected weaknesses through practical coding tasks and verified official documentation links.", bodyFont);
        desc.setSpacingAfter(10);
        doc.add(desc);

        // Derive plan items from struggling questions
        Map<String, String[]> resourceDirectory = Map.of(
                "Full-Stack Architecture", new String[]{"Build end-to-end caching layer with Redis & Next.js SSR.", "https://nextjs.org/docs"},
                "Database Performance", new String[]{"Benchmark B-Tree indexes and execution plans in PostgreSQL.", "https://www.postgresql.org/docs/current/indexes.html"},
                "Machine Learning & NLP", new String[]{"Implement TF-IDF vectorization and FastAPI serving with worker pools.", "https://fastapi.tiangolo.com/"},
                "API Architecture & Asynchronous I/O", new String[]{"Implement worker threads for CPU-heavy tasks without blocking the event loop.", "https://nodejs.org/api/worker_threads.html"},
                "Scalability & System Design", new String[]{"Design idempotent transactional outbox pattern with message queues.", "https://microservices.io/patterns/data/transactional-outbox.html"}
        );

        PdfPTable planTable = new PdfPTable(4);
        planTable.setWidthPercentage(100);
        planTable.setWidths(new float[]{15, 25, 35, 25});
        planTable.setSpacingAfter(16);

        addTableHeaderCell(planTable, "Priority");
        addTableHeaderCell(planTable, "Topic Focus");
        addTableHeaderCell(planTable, "Recommended Practical Coding Task");
        addTableHeaderCell(planTable, "Official Documentation");

        int itemsAdded = 0;
        Set<String> processedTopics = new HashSet<>();

        for (InterviewQuestion q : questions) {
            InterviewAnswer a = answerMap.get(q.getId());
            boolean isSkipped = a != null && a.getEvaluationStatus() == EvaluationStatus.SKIPPED;
            BigDecimal s = a != null && a.getScore() != null ? a.getScore() : BigDecimal.ZERO;

            if (isSkipped || s.compareTo(BigDecimal.valueOf(6.0)) < 0) {
                String cat = q.getCategory() != null ? q.getCategory() : "Technical Architecture";
                if (!processedTopics.contains(cat)) {
                    processedTopics.add(cat);
                    itemsAdded++;

                    String priority = isSkipped ? "HIGH" : "MEDIUM";
                    Color priColor = isSkipped ? ROSE : AMBER;
                    String[] guidance = resourceDirectory.getOrDefault(cat, new String[]{
                            "Refactor project code to isolate concerns and write unit tests.",
                            "https://developer.mozilla.org/en-US/"
                    });

                    addTableCell(planTable, priority, true, priColor);
                    addTableCell(planTable, cat, false, NAVY_DARK);
                    addTableCell(planTable, guidance[0], false, SLATE_TEXT);
                    addTableCell(planTable, guidance[1], false, TEAL_PRIMARY);
                }
            }
        }

        // If candidate excelled, add advanced development tasks
        if (itemsAdded == 0) {
            addTableCell(planTable, "LOW", true, EMERALD);
            addTableCell(planTable, "Distributed Observability", false, NAVY_DARK);
            addTableCell(planTable, "Integrate OpenTelemetry distributed tracing and metrics in API gateways.", false, SLATE_TEXT);
            addTableCell(planTable, "https://opentelemetry.io/docs/", false, TEAL_PRIMARY);
        }

        doc.add(planTable);
    }

    // ---------------------------------------------------------------------------------------------
    // SECTION 8: Personalized Next Interview Plan
    // ---------------------------------------------------------------------------------------------
    private void addSection8NextInterviewPlan(Document doc, InterviewSession session, List<InterviewQuestion> questions,
                                             Map<UUID, InterviewAnswer> answerMap) throws DocumentException {
        addSectionHeader(doc, "Section 7 — Personalized Next Interview Progression Plan");

        PdfPTable nextCard = new PdfPTable(1);
        nextCard.setWidthPercentage(100);
        nextCard.setSpacingBefore(6);
        nextCard.setSpacingAfter(16);

        PdfPCell c = new PdfPCell();
        c.setBackgroundColor(BG_LIGHT);
        c.setBorderColor(BORDER_GRAY);
        c.setPadding(10);

        Paragraph title = new Paragraph("Recommended Strategy for Next Assessment Session:", FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, NAVY_DARK));
        c.addElement(title);

        List<String> retrySkills = new ArrayList<>();
        for (InterviewQuestion q : questions) {
            InterviewAnswer a = answerMap.get(q.getId());
            boolean isSkipped = a != null && a.getEvaluationStatus() == EvaluationStatus.SKIPPED;
            BigDecimal s = a != null && a.getScore() != null ? a.getScore() : BigDecimal.ZERO;
            if (isSkipped || s.compareTo(BigDecimal.valueOf(6.0)) < 0) {
                retrySkills.add(q.getSkillKey() != null ? q.getSkillKey() : q.getCategory());
            }
        }

        Paragraph p1;
        if (!retrySkills.isEmpty()) {
            p1 = new Paragraph("• Prioritized Retry Topics: In your upcoming session, the PrepPulse adaptive engine will automatically introduce conceptual variations for: " +
                    String.join(", ", retrySkills.stream().distinct().limit(3).toList()) + ".", bodyFont);
        } else {
            p1 = new Paragraph("• Mastered Baseline: Foundational questions answered successfully. Next session will elevate to ADVANCED system design and high-concurrency challenges.", bodyFont);
        }
        p1.setSpacingBefore(4);

        Paragraph p2 = new Paragraph("• Recommended Practice Mode: Combined (50% MCQ Diagnostic + 50% Voice Architecture Discussion)", bodyFont);
        p2.setSpacingBefore(3);

        Paragraph p3 = new Paragraph("• Difficulty Progression: Progress from " + session.getDifficulty().name() + " to " +
                (session.getDifficulty() == DifficultyLevel.BEGINNER ? "INTERMEDIATE" : "ADVANCED") + " once retry topics achieve >= 80% accuracy.", bodyFont);
        p3.setSpacingBefore(3);

        c.addElement(p1);
        c.addElement(p2);
        c.addElement(p3);
        nextCard.addCell(c);
        doc.add(nextCard);
    }

    // ---------------------------------------------------------------------------------------------
    // SECTION 9: Final Assessment
    // ---------------------------------------------------------------------------------------------
    private void addSection9FinalAssessment(Document doc, InterviewSession session, CandidateProfile profile,
                                           List<InterviewQuestion> questions, List<InterviewAnswer> answers) throws DocumentException {
        addSectionHeader(doc, "Section 8 — Final Examiner Assessment & Career Readiness");

        String candName = profile != null && profile.getFullName() != null ? profile.getFullName() : "Candidate";
        String targetRole = session.getTargetRole() != null ? session.getTargetRole() : "Software Engineer";

        int totalQ = session.getQuestionLimit() != null ? session.getQuestionLimit() : questions.size();
        int correctCount = 0;
        for (InterviewAnswer a : answers) {
            if (a.getEvaluationStatus() == EvaluationStatus.COMPLETED &&
                    a.getScore() != null && a.getScore().compareTo(BigDecimal.valueOf(6.0)) >= 0) {
                correctCount++;
            }
        }
        double accuracy = totalQ > 0 ? ((double) correctCount / totalQ) * 100 : 0.0;

        StringBuilder verdict = new StringBuilder();
        verdict.append("Candidate ").append(candName)
                .append(" completed a comprehensive ").append(session.getPracticeMode().name())
                .append(" assessment for the target role of '").append(targetRole).append("'. ");

        if (accuracy >= 80.0) {
            verdict.append("The candidate exhibited strong engineering fundamentals, consistent architectural trade-off reasoning, and impressive familiarity with the tools and frameworks listed on their resume. They are evaluated as technically well-prepared for engineering interviews for this role.");
        } else if (accuracy >= 50.0) {
            verdict.append("The candidate exhibits solid hands-on knowledge in primary web application workflows and core databases, but would benefit from targeted revision on asynchronous concurrency patterns and transaction isolation before entering final engineering panel interviews.");
        } else {
            verdict.append("The evaluation indicates substantial gaps in core technical topics. Focused study according to the Section 6 Learning Roadmap is strongly advised before re-attempting live panel assessments.");
        }

        PdfPTable finalCard = new PdfPTable(1);
        finalCard.setWidthPercentage(100);
        finalCard.setSpacingBefore(6);

        PdfPCell c = new PdfPCell();
        c.setBackgroundColor(BG_CARD);
        c.setBorderColor(BORDER_GRAY);
        c.setPadding(12);

        Paragraph conclHead = new Paragraph("Assessment Conclusion for " + targetRole + ":", FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, NAVY_DARK));
        Paragraph conclBody = new Paragraph(verdict.toString(), bodyFont);
        conclBody.setSpacingBefore(4);

        Paragraph signOff = new Paragraph("Assessment Engine: PrepPulse Unified AI Evaluation System • Report Validated Automatically Against Authoritative Rubrics", smallMuted);
        signOff.setSpacingBefore(8);

        c.addElement(conclHead);
        c.addElement(conclBody);
        c.addElement(signOff);
        finalCard.addCell(c);
        doc.add(finalCard);
    }

    // ---------------------------------------------------------------------------------------------
    // Helper Layout Utilities
    // ---------------------------------------------------------------------------------------------
    private void addSectionHeader(Document doc, String title) throws DocumentException {
        Paragraph p = new Paragraph(title, h1Font);
        p.setSpacingBefore(12);
        p.setSpacingAfter(8);
        doc.add(p);
        addHorizontalDivider(doc, BORDER_GRAY, 1f);
    }

    private void addHorizontalDivider(Document doc, Color color, float width) throws DocumentException {
        PdfPTable line = new PdfPTable(1);
        line.setWidthPercentage(100);
        line.setSpacingAfter(8);
        PdfPCell c = new PdfPCell();
        c.setBorder(Rectangle.BOTTOM);
        c.setBorderColorBottom(color);
        c.setBorderWidthBottom(width);
        c.setFixedHeight(1f);
        line.addCell(c);
        doc.add(line);
    }

    private void addMetaBox(PdfPTable table, String label, String value) {
        PdfPCell cell = new PdfPCell();
        cell.setBackgroundColor(BG_LIGHT);
        cell.setBorderColor(BORDER_GRAY);
        cell.setPadding(6);

        Paragraph lblP = new Paragraph(label, smallMuted);
        Paragraph valP = new Paragraph(value != null ? value : "—", FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, NAVY_DARK));
        valP.setSpacingBefore(2);

        cell.addElement(lblP);
        cell.addElement(valP);
        table.addCell(cell);
    }

    private void addMetricCard(PdfPTable table, String label, String value, Color textColor, Color bgColor) {
        PdfPCell cell = new PdfPCell();
        cell.setBackgroundColor(bgColor);
        cell.setBorderColor(textColor);
        cell.setBorderWidth(1f);
        cell.setPadding(8);
        cell.setHorizontalAlignment(Element.ALIGN_CENTER);

        Paragraph lblP = new Paragraph(label, smallMuted);
        lblP.setAlignment(Element.ALIGN_CENTER);
        Paragraph valP = new Paragraph(value, FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12, textColor));
        valP.setAlignment(Element.ALIGN_CENTER);
        valP.setSpacingBefore(2);

        cell.addElement(lblP);
        cell.addElement(valP);
        table.addCell(cell);
    }

    private void addTableHeaderCell(PdfPTable table, String text) {
        PdfPCell cell = new PdfPCell(new Phrase(text, FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, NAVY_DARK)));
        cell.setBackgroundColor(BG_CARD);
        cell.setBorderColor(BORDER_GRAY);
        cell.setPadding(6);
        table.addCell(cell);
    }

    private void addTableCell(PdfPTable table, String text, boolean alignCenter, Color textColor) {
        PdfPCell cell = new PdfPCell(new Phrase(text != null ? text : "—", FontFactory.getFont(FontFactory.HELVETICA, 8, textColor)));
        cell.setBackgroundColor(Color.WHITE);
        cell.setBorderColor(BORDER_GRAY);
        cell.setPadding(6);
        if (alignCenter) cell.setHorizontalAlignment(Element.ALIGN_CENTER);
        table.addCell(cell);
    }

    private List<String> parseJsonStringList(String json) {
        if (json == null || json.isBlank() || json.equals("[]")) return Collections.emptyList();
        try {
            return objectMapper.readValue(json, new TypeReference<List<String>>() {});
        } catch (Exception e) {
            return List.of(json.replace("[", "").replace("]", "").replace("\"", "").trim());
        }
    }

    // ---------------------------------------------------------------------------------------------
    // Page Event Helper for Headers, Footers and Total Page Count
    // ---------------------------------------------------------------------------------------------
    public static class HeaderFooterPageEvent extends PdfPageEventHelper {
        private PdfTemplate totalPagesTemplate;
        private BaseFont baseFont;

        @Override
        public void onOpenDocument(PdfWriter writer, Document document) {
            totalPagesTemplate = writer.getDirectContent().createTemplate(40, 16);
            try {
                baseFont = BaseFont.createFont(BaseFont.HELVETICA, BaseFont.WINANSI, BaseFont.NOT_EMBEDDED);
            } catch (Exception e) {
                log.warn("Failed to initialize base font for PDF page numbers: {}", e.getMessage());
            }
        }

        @Override
        public void onEndPage(PdfWriter writer, Document document) {
            PdfContentByte cb = writer.getDirectContent();
            int pageNumber = writer.getPageNumber();

            // Header (on pages 2+)
            if (pageNumber > 1 && baseFont != null) {
                cb.beginText();
                cb.setFontAndSize(baseFont, 8);
                cb.setColorFill(new Color(100, 116, 139));
                cb.showTextAligned(Element.ALIGN_LEFT, "PrepPulse AI — Interview Assessment Report", document.left(), document.top() + 10, 0);
                cb.endText();

                cb.setLineWidth(0.5f);
                cb.setColorStroke(new Color(226, 232, 240));
                cb.moveTo(document.left(), document.top() + 5);
                cb.lineTo(document.right(), document.top() + 5);
                cb.stroke();
            }

            // Footer (on all pages)
            if (baseFont != null) {
                cb.setLineWidth(0.5f);
                cb.setColorStroke(new Color(226, 232, 240));
                cb.moveTo(document.left(), document.bottom() - 8);
                cb.lineTo(document.right(), document.bottom() - 8);
                cb.stroke();

                String footerText = "Confidential Candidate Evaluation • Page " + pageNumber + " of ";
                float textWidth = baseFont.getWidthPoint(footerText, 8);
                float centerX = (document.left() + document.right()) / 2;

                cb.beginText();
                cb.setFontAndSize(baseFont, 8);
                cb.setColorFill(new Color(100, 116, 139));
                cb.showTextAligned(Element.ALIGN_CENTER, footerText, centerX - 12, document.bottom() - 20, 0);
                cb.endText();

                cb.addTemplate(totalPagesTemplate, centerX - 12 + (textWidth / 2), document.bottom() - 20);
            }
        }

        @Override
        public void onCloseDocument(PdfWriter writer, Document document) {
            if (totalPagesTemplate != null && baseFont != null) {
                totalPagesTemplate.beginText();
                totalPagesTemplate.setFontAndSize(baseFont, 8);
                totalPagesTemplate.setColorFill(new Color(100, 116, 139));
                totalPagesTemplate.showText(String.valueOf(writer.getPageNumber() - 1));
                totalPagesTemplate.endText();
            }
        }
    }
}
