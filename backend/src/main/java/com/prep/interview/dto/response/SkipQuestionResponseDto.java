package com.prep.interview.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SkipQuestionResponseDto {

    private UUID sessionId;
    private UUID questionId;
    private boolean isSessionComplete;
    private boolean nextQuestionAvailable;
    private int currentQuestionNumber;
    private int totalQuestions;
    private String status;
}
