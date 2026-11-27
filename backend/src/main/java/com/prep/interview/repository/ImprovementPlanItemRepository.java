package com.prep.interview.repository;

import com.prep.interview.entity.ImprovementPlanItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface ImprovementPlanItemRepository extends JpaRepository<ImprovementPlanItem, UUID> {
    List<ImprovementPlanItem> findBySessionIdOrderByPriorityAsc(UUID sessionId);
    void deleteBySessionId(UUID sessionId);
}
