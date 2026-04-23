package com.goodee.b2b.settlement.repository;

import com.goodee.b2b.settlement.entity.SettlementItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface SettlementItemRepository extends JpaRepository<SettlementItem, Long> {

    @Query("SELECT si FROM SettlementItem si WHERE si.orderment.orderId = :ordermentId")
    Optional<SettlementItem> findByOrdermentId(@Param("ordermentId") Long ordermentId);

}