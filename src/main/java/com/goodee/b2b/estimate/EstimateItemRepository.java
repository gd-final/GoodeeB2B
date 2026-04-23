package com.goodee.b2b.estimate;

import com.goodee.b2b.estimate.history.EstimateHistoryItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EstimateItemRepository extends JpaRepository<EstimateItem, Long> {
    List<EstimateItem> findByEstimateId(Long estimateId);

    // List<EstimateItem> findByOrdermentId(Long ordermentId);

    List<EstimateItem> findAllByIdIn(List<Long> ids);



}
