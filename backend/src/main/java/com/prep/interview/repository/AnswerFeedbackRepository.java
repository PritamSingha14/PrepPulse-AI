package com.prep.interview.repository;

import com.prep.interview.entity.AnswerFeedback;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface AnswerFeedbackRepository extends JpaRepository<AnswerFeedback, UUID> {
    Optional<AnswerFeedback> findByAnswerId(UUID answerId);
}
