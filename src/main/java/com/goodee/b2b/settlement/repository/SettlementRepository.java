package com.goodee.b2b.settlement.repository;

import com.goodee.b2b.settlement.entity.Settlement;
import com.goodee.b2b.settlement.enums.SettlementStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface SettlementRepository extends JpaRepository<Settlement, Long>, SettlementRepositoryCustom {

    Optional<Settlement> findBySellerIdAndSettlementDateBetween(
            Long sellerId, LocalDateTime start, LocalDateTime end);

    // 등급 반영 쿼리 - 쿼츠
    @Query("SELECT s.seller.id, SUM(s.totalSaleAmount) FROM Settlement s WHERE s.createdAt BETWEEN :start AND :end GROUP BY s.seller.id")
    List<Object[]> sumTotalSaleAmountBySellerBetween(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    // 지난 달 정산 중 특정 상태들 조회
    List<Settlement> findBySettlementStatusInAndSettlementDateBetween(
            List<SettlementStatus> statuses,
            LocalDateTime start,
            LocalDateTime end);

}