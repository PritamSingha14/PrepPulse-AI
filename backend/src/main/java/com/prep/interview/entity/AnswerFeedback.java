package com.prep.interview.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "answer_feedbacks")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AnswerFeedback {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "answer_id", nullable = false, unique = true)
    private UUID answerId;

    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal overallScore;

    @Column(precision = 5, scale = 2)
    private BigDecimal correctnessScore;

    @Column(precision = 5, scale = 2)
    private BigDecimal completenessScore;

    @Column(precision = 5, scale = 2)
    private BigDecimal reasoningScore;

    @Column(precision = 5, scale = 2)
    private BigDecimal clarityScore;

    @Column(columnDefinition = "TEXT")
    private String strengthsJson;

    @Column(columnDefinition = "TEXT")
    private String missingConceptsJson;

    @Column(columnDefinition = "TEXT")
    private String incorrectConceptsJson;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String explanation;

    @Column(columnDefinition = "TEXT")
    private String improvedAnswer;

    @Column(length = 20)
    private String rubricVersion;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;
}
