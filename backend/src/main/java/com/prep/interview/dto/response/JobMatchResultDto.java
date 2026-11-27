package com.prep.interview.dto.response;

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
public class JobMatchResultDto {

    private UUID jobDescriptionId;
    private List<String> matchingSkills;
    private List<String> partialSkills;
    private List<String> missingSkills;
    private Double matchPercentage;
    private List<String> suggestedFocusTopics;
}
