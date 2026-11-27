package com.prep.interview.dto.response;

import com.prep.interview.enums.DifficultyLevel;
import com.prep.interview.enums.QuestionType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PublicQuestionDto {

    private UUID id;
    private UUID sessionId;
    private Integer sequenceNumber;
    private Integer totalQuestions;
    private QuestionType questionType;
    private String category;
    private String skillKey;
    private DifficultyLevel difficulty;
    private String questionText;
    private List<QuestionOptionDto> options;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class QuestionOptionDto {
        private String id;
        private String text;
    }
}
