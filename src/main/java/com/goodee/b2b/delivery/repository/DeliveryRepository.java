package com.goodee.b2b.delivery.repository;

import com.goodee.b2b.delivery.entity.Delivery;
import com.goodee.b2b.delivery.enums.DeliveryStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface DeliveryRepository extends JpaRepository<Delivery, Long>, DeliveryRepositoryCustom {

    @EntityGraph(attributePaths = {"items"})
    Optional<Delivery> findWithDetailById(Long id);


    @Query("""
    SELECT d.ordermentId
    FROM Delivery d
    GROUP BY d.ordermentId
    HAVING COUNT(d.id) = SUM(CASE WHEN d.statusCode = :status THEN 1 ELSE 0 END)
""")
    List<Long> findOrdermentIdsByCommonDeliveryStatus(@Param("status") DeliveryStatus deliveryStatus);

    // 스케줄러용
    @Query("""
    SELECT d FROM Delivery d
    WHERE d.trackingNumber IS NOT NULL
    AND d.carrier = '우체국'
    AND d.statusCode <> com.goodee.b2b.delivery.enums.DeliveryStatus.DELIVERED
""")
    List<Delivery> findInProgressPostDeliveries();

    @Query("""
    SELECT d FROM Delivery d
    WHERE d.statusCode = 'DELIVERED'
    AND d.confirmedAt IS NULL
    AND EXISTS (
        SELECT 1 FROM DeliveryHistory h
        WHERE h.delivery = d
        AND h.statusCode = 'DELIVERED'
        AND h.created <= :threshold
    )
""")
    List<Delivery> findAutoConfirmTargets(@Param("threshold") LocalDateTime threshold);
}