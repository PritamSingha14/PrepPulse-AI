package com.prep.interview.entity;

import com.prep.interview.enums.EvaluationStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "interview_answers", indexes = {
    @Index(name = "idx_answer_session", columnList = "session_id"),
    @Index(name = "idx_answer_question", columnList = "question_id")
})
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InterviewAnswer {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "session_id", nullable = false)
    private UUID sessionId;

    @Column(name = "question_id", nullable = false)
    private UUID questionId;

    @Column(columnDefinition = "TEXT")
    private String answerText;

    @Column(length = 10)
    private String selectedOptionId;

    @Column(columnDefinition = "TEXT")
    private String transcriptText;

    private Integer answerDurationSeconds;

    @CreationTimestamp
    @Column(nullable = false)
    private Instant submittedAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private EvaluationStatus evaluationStatus;

    @Column(precision = 5, scale = 2)
    private BigDecimal score;
}
