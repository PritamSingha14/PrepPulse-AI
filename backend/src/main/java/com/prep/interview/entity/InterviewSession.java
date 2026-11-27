package com.prep.interview.entity;

import com.prep.interview.enums.*;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "interview_sessions", indexes = {
    @Index(name = "idx_session_candidate", columnList = "candidate_profile_id"),
    @Index(name = "idx_session_status", columnList = "status")
})
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InterviewSession {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "candidate_profile_id", nullable = false)
    private UUID candidateProfileId;

    @Column(name = "user_id")
    private UUID userId;

    @Column(name = "job_description_id")
    private UUID jobDescriptionId;

    @Column(nullable = false, length = 150)
    private String targetRole;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private PracticeMode practiceMode;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private InterviewType interviewType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private DifficultyLevel difficulty;

    @Column(nullable = false)
    private Integer questionLimit;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private SessionStatus status;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private SessionStage currentStage;

    @Column(nullable = false)
    @Builder.Default
    private Integer currentQuestionNumber = 1;

    private Instant startedAt;
    private Instant completedAt;

    @Column(precision = 5, scale = 2)
    private BigDecimal overallScore;

    @Column(precision = 5, scale = 2)
    private BigDecimal mcqScore;

    @Column(precision = 5, scale = 2)
    private BigDecimal voiceScore;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;
}
