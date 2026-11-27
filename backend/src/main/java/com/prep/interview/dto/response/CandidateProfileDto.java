package com.prep.interview.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CandidateProfileDto {

    private UUID id;
    private UUID userId;
    private String fullName;
    private String targetRole;
    private List<EducationItemDto> education;
    private List<CandidateSkillDto> skills;
    private List<ExperienceItemDto> experience;
    private List<ProjectItemDto> projects;
    private List<String> certifications;
    private UUID resumeDocumentId;
    private Instant updatedAt;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CandidateSkillDto {
        private String name;
        private String category;
        private String proficiency;
        private boolean isUserAdded;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ProjectItemDto {
        private String title;
        private String description;
        private List<String> technologies;
        private String role;
        private List<String> highlights;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ExperienceItemDto {
        private String company;
        private String role;
        private String startDate;
        private String endDate;
        private boolean isCurrent;
        private List<String> responsibilities;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class EducationItemDto {
        private String institution;
        private String degree;
        private String fieldOfStudy;
        private Integer graduationYear;
    }
}
