package com.prep.interview.dto.response;

import com.prep.interview.enums.DifficultyLevel;
import com.prep.interview.enums.InterviewType;
import com.prep.interview.enums.PracticeMode;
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
public class SessionHistoryItemDto {
    private UUID sessionId;
    private String targetRole;
    private PracticeMode practiceMode;
    private InterviewType interviewType;
    private DifficultyLevel difficulty;
    private Integer questionCount;
    private BigDecimal overallScore;
    private Instant completedAt;
    private SessionStatus status;
}
