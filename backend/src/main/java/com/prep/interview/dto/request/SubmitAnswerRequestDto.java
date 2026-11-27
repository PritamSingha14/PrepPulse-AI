package com.prep.interview.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SubmitAnswerRequestDto {

    @NotNull(message = "questionId is required")
    private UUID questionId;

    private String selectedOptionId;

    private String answerText;

    private String transcriptText;

    @Min(value = 0, message = "Duration must be non-negative")
    private Integer answerDurationSeconds;
}
