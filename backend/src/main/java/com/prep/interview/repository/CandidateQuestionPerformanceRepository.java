package com.prep.interview.repository;

import com.prep.interview.entity.CandidateQuestionPerformance;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface CandidateQuestionPerformanceRepository extends JpaRepository<CandidateQuestionPerformance, UUID> {

    Optional<CandidateQuestionPerformance> findByUserIdAndQuestionText(UUID userId, String questionText);

    List<CandidateQuestionPerformance> findByUserIdAndNeedsRevisionTrueOrderByConsecutiveIncorrectCountDescLastAttemptDateAsc(UUID userId);

    List<CandidateQuestionPerformance> findByUserIdOrderByLastAttemptDateDesc(UUID userId);

    @Query("SELECT cqp FROM CandidateQuestionPerformance cqp WHERE cqp.userId = :userId AND cqp.needsRevision = true ORDER BY cqp.consecutiveIncorrectCount DESC, cqp.lastAttemptDate ASC")
    List<CandidateQuestionPerformance> findRevisionQuestions(@Param("userId") UUID userId);

    long countByUserIdAndNeedsRevisionTrue(UUID userId);
}
