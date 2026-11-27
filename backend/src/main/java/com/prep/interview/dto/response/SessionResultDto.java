package com.prep.interview.dto.response;

import com.prep.interview.enums.ConfidenceLevel;
import com.prep.interview.enums.DifficultyLevel;
import com.prep.interview.enums.PlanItemStatus;
import com.prep.interview.enums.PracticeMode;
import com.prep.interview.enums.PriorityLevel;
import com.prep.interview.enums.QuestionType;
import com.prep.interview.enums.SessionStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SessionResultDto {

    private UUID sessionId;
    private String targetRole;
    private PracticeMode practiceMode;
    private DifficultyLevel difficulty;
    private SessionStatus status;
    private BigDecimal overallScore;
    private BigDecimal mcqScore;
    private BigDecimal voiceScore;
    private Integer totalQuestions;
    private Integer answeredQuestions;
    private Integer skippedQuestions;
    private Integer evaluatedQuestions;
    private Integer correctAnswers;
    private Integer incorrectAnswers;
    private Integer unansweredQuestions;
    private List<SkillAssessmentDto> skillAssessments;
    private List<String> topStrengths;
    private List<String> keyWeaknesses;
    private List<ImprovementPlanItemDto> improvementPlan;
    private List<QuestionReviewItemDto> questionsReview;
    private Instant completedAt;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SkillAssessmentDto {
        private String skillKey;
        private String skillName;
        private BigDecimal score;
        private BigDecimal maxScore;
        private Integer evidenceCount;
        private ConfidenceLevel confidenceLevel;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ImprovementPlanItemDto {
        private UUID id;
        private String topic;
        private String reason;
        private PriorityLevel priority;
        private String suggestedActivity;
        private String resourceUrl;
        private PlanItemStatus status;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class QuestionReviewItemDto {
        private UUID questionId;
        private Integer sequenceNumber;
        private QuestionType questionType;
        private String category;
        private String questionText;
        private String candidateAnswer;
        private String correctOptionId;
        private BigDecimal score;
        private String feedbackExplanation;
        private String sampleAnswer;
    }
}
