package com.goodee.b2b.orderment;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface OrdermentRepository extends JpaRepository<Orderment, Long>, OrdermentRepositoryCustom {
    Optional<Orderment> findByOrderId(Long orderId);

    boolean existsByEstimateId(Long id);


    // 등급 반영 쿼리 - 쿼츠
    @Query("SELECT o.buyerId, SUM(o.finalTotalPrice) FROM Orderment o WHERE o.completedAt BETWEEN :start AND :end GROUP BY o.buyerId")
    List<Object[]> sumFinalTotalPriceByBuyerBetween(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    @Query("""
        SELECT o
        FROM Orderment o
        JOIN Product p ON p.id = o.productId
        WHERE o.buyerId IN :buyerIds
        AND o.orderStatus IN :statuses
        ORDER BY o.completedAt ASC
    """)
    List<Orderment> findAllPurchaseItems(@Param("buyerIds") List<Long> buyerIds, @Param("statuses") List<OrderStatus> statuses);

    // 부모 or 부모의자식 계정이 생성한 제품을 참조하는 주문서 찾기(주문완료, 배송중 상태인것만) -> 판매 진행 중 건수
    @Query("""
                SELECT o
                FROM Orderment o
                JOIN Product p ON p.id = o.productId
                WHERE p.member.id IN :sellerIds
                AND o.orderStatus IN :statuses
                ORDER BY o.completedAt ASC
            """)
    List<Orderment> findOrdersByProductOwnerIdsAndStatuses(@Param("sellerIds") List<Long> sellerIds, @Param("statuses") List<OrderStatus> statuses);

}
