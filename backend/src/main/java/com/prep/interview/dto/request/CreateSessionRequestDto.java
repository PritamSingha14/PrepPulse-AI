package com.prep.interview.dto.request;

import com.prep.interview.enums.DifficultyLevel;
import com.prep.interview.enums.InterviewType;
import com.prep.interview.enums.PracticeMode;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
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
public class CreateSessionRequestDto {

    @NotNull(message = "candidateProfileId is required")
    private UUID candidateProfileId;

    private UUID jobDescriptionId;

    @NotBlank(message = "targetRole is required")
    private String targetRole;

    @NotNull(message = "practiceMode is required")
    private PracticeMode practiceMode;

    @NotNull(message = "interviewType is required")
    private InterviewType interviewType;

    @NotNull(message = "difficulty is required")
    private DifficultyLevel difficulty;

    @NotNull(message = "questionLimit is required")
    @Min(value = 3, message = "Minimum 3 questions required")
    @Max(value = 50, message = "Maximum 50 questions permitted")
    private Integer questionLimit;
}
