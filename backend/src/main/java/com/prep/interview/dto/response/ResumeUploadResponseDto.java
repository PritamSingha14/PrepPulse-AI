package com.prep.interview.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ResumeUploadResponseDto {

    private UUID resumeDocumentId;
    private String originalFileName;
    private String contentType;
    private Long fileSizeBytes;
    private String fileSha256;
    private CandidateProfileDto extractedProfile;
    private Map<String, Long> stageTimingsMs;
    private Long totalDurationMs;
}
