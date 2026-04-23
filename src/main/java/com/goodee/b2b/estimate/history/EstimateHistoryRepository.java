package com.goodee.b2b.estimate.history;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EstimateHistoryRepository extends JpaRepository<EstimateHistory, Long> {
    List<EstimateHistory> findByEstimateIdOrderByCreatedAtAsc(Long estimateId);
}

