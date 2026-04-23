package com.goodee.b2b.delivery.repository;

import com.goodee.b2b.delivery.entity.DeliveryItem;
import com.goodee.b2b.delivery.enums.DeliveryItemStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface DeliveryItemRepository extends JpaRepository<DeliveryItem, Long> {

    List<DeliveryItem> findByDeliveryId(Long deliveryId);

    // 벌크 업데이트
    @Modifying
    @Query("UPDATE DeliveryItem di SET di.deliveryItemStatus = :status WHERE di.delivery.id = :deliveryId")
    void updateStatusByDeliveryId(@Param("deliveryId") Long deliveryId,
                                  @Param("status") DeliveryItemStatus status);
}