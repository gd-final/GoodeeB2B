package com.goodee.b2b.estimate.history;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EstimateHistoryItemRepository extends JpaRepository<EstimateHistoryItem, Long> {
    List<EstimateHistoryItem> findByHistoryId(Long historyId);
}


