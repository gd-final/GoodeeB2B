package com.goodee.b2b.delivery.repository;

import com.goodee.b2b.delivery.entity.Refund;
import com.goodee.b2b.delivery.enums.RefundStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface RefundRepository extends JpaRepository<Refund, Long> {

    // 반품 신청 중복 체크
    boolean existsByDeliveryIdAndDeliveryItemId(Long deliveryId, Long deliveryItemId);

    // 배송 기준 반품 목록 (상세 페이지용)
    List<Refund> findAllByDeliveryId(Long deliveryId);

    // 회수 운송장 추적 대상 (COLLECTING 상태인 것들)
    List<Refund> findAllByRefundStatus(RefundStatus refundStatus);

    // 특정 환불 상태를 가진 주문서 id 목록 조회 (스케줄러용)
    // ex) 환불상태 or 반품반려 상태가 하나라도있는 주문서 조회
    @Query("""
        SELECT DISTINCT r.ordermentId
        FROM Refund r
        WHERE r.refundStatus = :refundStatus
    """)
    List<Long> findOrdermentIdsByRefundStatus(RefundStatus refundStatus);
}