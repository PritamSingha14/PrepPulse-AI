package com.prep.interview.repository;

import com.prep.interview.entity.InterviewQuestion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface InterviewQuestionRepository extends JpaRepository<InterviewQuestion, UUID> {
    List<InterviewQuestion> findBySessionIdOrderBySequenceNumberAsc(UUID sessionId);
    Optional<InterviewQuestion> findBySessionIdAndSequenceNumber(UUID sessionId, Integer sequenceNumber);

    @Query("SELECT q.questionText FROM InterviewQuestion q, InterviewSession s " +
           "WHERE q.sessionId = s.id AND ((:userId IS NOT NULL AND s.userId = :userId) OR s.candidateProfileId = :profileId) " +
           "ORDER BY q.createdAt DESC")
    List<String> findPastQuestionTexts(@Param("userId") UUID userId, @Param("profileId") UUID profileId);
}
