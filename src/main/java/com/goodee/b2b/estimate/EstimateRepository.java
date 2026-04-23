package com.goodee.b2b.estimate;

import com.goodee.b2b.estimate.history.EstimateHistory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

public interface EstimateRepository extends JpaRepository<Estimate, Long>, EstimateRepositoryCustom {

    // 상품 삭제 가능 여부 체크
    boolean existsByProduct_IdAndEstimateStatusIn(Long productId, List<EstimateStatus> statuses);

    List<Estimate> findByProduct_IdAndEstimateStatusIn(Long productId, Collection<EstimateStatus> estimateStatuses);


    // (판매자) 요청받은 견적서 조회
    Page<Estimate> findBySeller_EmailOrderByCreatedAtDesc(String email, Pageable pageable);


    Long countByProductIdAndEstimateStatus(Long productId, EstimateStatus Status);

    // 요청 상태로 일정 시간 이상 지난 견적서 조회
    @Query("""
                SELECT e
                FROM Estimate e
                WHERE e.estimateStatus = :status
                AND e.createdAt <= :deadline
                AND e.sellerRespondedAt IS NULL
            """)
    List<Estimate> findExpiredRequestedEstimates(@Param("status") EstimateStatus status, @Param("deadline") LocalDateTime deadline);

    // 견적 승인후 구매자 미결제 시 상태 변경을 위한 조회
    @Query("""
                SELECT e
                FROM Estimate e
                WHERE e.estimateStatus = :status
                AND COALESCE(e.buyerConfirmedAt, e.sellerRespondedAt, e.updatedAt, e.createdAt) <= :deadline
                AND NOT EXISTS (
                    SELECT 1
                    FROM Orderment o
                    WHERE o.estimateId = e.estimateId
                )
            """)
    List<Estimate> findExpiredApprovedEstimatesWithoutOrder(EstimateStatus estimateStatus, LocalDateTime deadline);
}