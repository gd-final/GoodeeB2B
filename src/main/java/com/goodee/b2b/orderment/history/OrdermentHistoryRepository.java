package com.goodee.b2b.orderment.history;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OrdermentHistoryRepository extends JpaRepository<OrdermentHistory, Long> {
    List<OrdermentHistory> findByOrderIdOrderByCreatedAtAsc(Long orderId);
}
