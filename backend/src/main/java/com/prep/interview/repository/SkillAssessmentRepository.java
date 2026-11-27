package com.prep.interview.repository;

import com.prep.interview.entity.SkillAssessment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface SkillAssessmentRepository extends JpaRepository<SkillAssessment, UUID> {
    List<SkillAssessment> findBySessionIdOrderByScoreDesc(UUID sessionId);
    void deleteBySessionId(UUID sessionId);
}
