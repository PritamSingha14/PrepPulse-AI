package com.prep.interview.dto.request;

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
public class SkipQuestionRequestDto {

    @NotNull(message = "Question ID is required to skip")
    private UUID questionId;

    private Integer durationSeconds;
}
