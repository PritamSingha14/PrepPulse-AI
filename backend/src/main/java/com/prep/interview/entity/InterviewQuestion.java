package com.prep.interview.entity;

import com.prep.interview.enums.DifficultyLevel;
import com.prep.interview.enums.QuestionStatus;
import com.prep.interview.enums.QuestionType;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "interview_questions", indexes = {
    @Index(name = "idx_question_session", columnList = "session_id")
})
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InterviewQuestion {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "session_id", nullable = false)
    private UUID sessionId;

    @Column(nullable = false)
    private Integer sequenceNumber;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private QuestionType questionType;

    @Enumerated(EnumType.STRING)
    @Column(length = 30)
    @Builder.Default
    private QuestionStatus status = QuestionStatus.PENDING;

    @Column(nullable = false, length = 120)
    private String category;

    @Column(nullable = false, length = 80)
    private String skillKey;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private DifficultyLevel difficulty;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String questionText;

    @Column(columnDefinition = "TEXT")
    private String optionsJson;

    // Server-only fields: never leaked to candidate prior to submission
    @Column(length = 10)
    private String correctOptionId;

    @Column(columnDefinition = "TEXT")
    private String sampleAnswer;

    @Column(columnDefinition = "TEXT")
    private String rubricPrompt;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;
}
