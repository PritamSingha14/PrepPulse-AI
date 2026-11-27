package com.prep.interview.dto.response;

import com.prep.interview.enums.DifficultyLevel;
import com.prep.interview.enums.InterviewType;
import com.prep.interview.enums.PracticeMode;
import com.prep.interview.enums.SessionStage;
import com.prep.interview.enums.SessionStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SessionResponseDto {

    private UUID id;
    private UUID candidateProfileId;
    private UUID jobDescriptionId;
    private String targetRole;
    private PracticeMode practiceMode;
    private InterviewType interviewType;
    private DifficultyLevel difficulty;
    private Integer questionLimit;
    private SessionStatus status;
    private SessionStage currentStage;
    private Integer currentQuestionNumber;
    private Instant startedAt;
    private Instant completedAt;
    private BigDecimal overallScore;
    private BigDecimal mcqScore;
    private BigDecimal voiceScore;
    private Instant createdAt;
}
