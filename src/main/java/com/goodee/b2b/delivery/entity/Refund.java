package com.goodee.b2b.delivery.entity;

import com.goodee.b2b.delivery.enums.DeliveryType;
import com.goodee.b2b.delivery.enums.RefundStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.sql.Timestamp;

@Entity
@Table(name = "refund")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Refund {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "orderment_id", nullable = false)
    private Long ordermentId;

    @Column(name = "delivery_id", nullable = false)
    private Long deliveryId;

    @Column(name = "delivery_item_id", nullable = false)
    private Long deliveryItemId;

    @Enumerated(EnumType.STRING)
    @Column(name = "delivery_type", nullable = false, length = 20)
    private DeliveryType deliveryType;

    // 회수 운송장 - 등록 전 null
    @Column(name = "tracking_number", length = 100)
    private String trackingNumber;

    // 회수 택배사 - 등록 전 null
    @Column(name = "carrier", length = 100)
    private String carrier;

    @Enumerated(EnumType.STRING)
    @Column(name = "refund_status", nullable = false, length = 20)
    @Builder.Default
    private RefundStatus refundStatus = RefundStatus.REQUESTED;

    // 반품 신청 사유
    @Column(name = "reason", nullable = false, length = 50)
    private String reason;

    // 반려 시에만 입력
    @Column(name = "reject_reason", columnDefinition = "TEXT")
    private String rejectReason;

    // 환불 금액 - 승인 시 입력
    @Column(name = "refund_amount")
    private Integer refundAmount;

    @Column(name = "refund_quantity", nullable = false)
    @Builder.Default
    private Integer refundQuantity = 1;

    @CreationTimestamp
    @Column(name = "created", nullable = false, updatable = false)
    private Timestamp created;

    @UpdateTimestamp
    @Column(name = "updated", nullable = false)
    private Timestamp updated;
}