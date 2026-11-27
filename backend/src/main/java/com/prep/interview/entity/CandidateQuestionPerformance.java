package com.prep.interview.entity;

import com.prep.interview.enums.DifficultyLevel;
import com.prep.interview.enums.QuestionType;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "candidate_question_performance", indexes = {
    @Index(name = "idx_cqp_user", columnList = "user_id"),
    @Index(name = "idx_cqp_user_revision", columnList = "user_id, needs_revision"),
    @Index(name = "idx_cqp_user_skill", columnList = "user_id, skill_key")
})
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CandidateQuestionPerformance {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String questionText;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private QuestionType questionType;

    @Column(length = 120)
    private String category;

    @Column(length = 80)
    private String skillKey;

    @Enumerated(EnumType.STRING)
    @Column(length = 30)
    private DifficultyLevel difficulty;

    @Column(columnDefinition = "TEXT")
    private String optionsJson;

    @Column(length = 10)
    private String correctOptionId;

    @Column(columnDefinition = "TEXT")
    private String sampleAnswer;

    private Instant lastAttemptDate;

    @Column(nullable = false)
    @Builder.Default
    private Integer attemptCount = 1;

    @Column(nullable = false)
    @Builder.Default
    private Integer correctCount = 0;

    @Column(nullable = false)
    @Builder.Default
    private Integer consecutiveIncorrectCount = 0;

    @Column(precision = 5, scale = 2)
    private BigDecimal lastScore;

    @Column(nullable = false)
    @Builder.Default
    private Boolean needsRevision = true;

    @Column(name = "last_session_id")
    private UUID lastSessionId;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private Instant updatedAt;
}
