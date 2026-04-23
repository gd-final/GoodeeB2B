package com.goodee.b2b.settlement.repository;

import com.goodee.b2b.settlement.entity.SettlementDispute;
import com.goodee.b2b.settlement.enums.DisputeStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SettlementDisputeRepository extends JpaRepository<SettlementDispute, Long> {

    boolean existsBySettlementIdAndOrdermentIdAndDisputeStatusIn(
            Long settlementId, Long ordermentId, List<DisputeStatus> statuses);

    List<SettlementDispute> findBySettlementIdOrderByCreatedAtDesc(Long settlementId);

    // 모든 dispute 처리 완료 여부 확인용
    boolean existsBySettlementIdAndDisputeStatusIn(
            Long settlementId, List<DisputeStatus> statuses);

    // 특정 settlement들의 미처리(REQUESTED/REVIEWING) dispute 조회
    List<SettlementDispute> findBySettlementIdInAndDisputeStatusIn(
            List<Long> settlementIds,
            List<DisputeStatus> statuses);
}