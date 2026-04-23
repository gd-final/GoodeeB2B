package com.goodee.b2b.delivery.repository;

import com.goodee.b2b.delivery.entity.DeliveryHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DeliveryHistoryRepository extends JpaRepository<DeliveryHistory, Long> {

    // 반품/이력 관리 때 사용
    List<DeliveryHistory> findByDeliveryIdOrderByCreatedAsc(Long deliveryId);
}