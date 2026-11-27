package com.prep.interview.dto.response;

import com.prep.interview.enums.EvaluationStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AnswerEvaluationResponseDto {

    private UUID answerId;
    private UUID sessionId;
    private UUID questionId;
    private EvaluationStatus evaluationStatus;
    private BigDecimal score;
    private AnswerFeedbackDto feedback;
    private boolean isSessionComplete;
    private boolean nextQuestionAvailable;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AnswerFeedbackDto {
        private BigDecimal overallScore;
        private BigDecimal correctnessScore;
        private BigDecimal completenessScore;
        private BigDecimal reasoningScore;
        private BigDecimal clarityScore;
        private List<String> strengths;
        private List<String> missingConcepts;
        private List<String> incorrectConcepts;
        private String explanation;
        private String improvedAnswer;
        private String correctOptionId;
    }
}
