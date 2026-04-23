package com.goodee.b2b.delivery.entity;

import com.goodee.b2b.delivery.enums.DeliveryStatus;
import com.goodee.b2b.delivery.enums.DeliveryType;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.sql.Timestamp;
import java.util.LinkedHashSet;
import java.util.Set;

@Entity
@Table(name = "delivery")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Delivery {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "orderment_id", nullable = false)
    private Long ordermentId;

    // 분할 배송 순번 (1번 배송지, 2번 배송지 구분)
    @Column(name = "seq", nullable = false)
    private Integer seq;

    @Enumerated(EnumType.STRING)
    @Column(name = "delivery_type", nullable = false, length = 20)
    private DeliveryType deliveryType;

    // 배송지 확정 시 스냅샷 복사 — address_id로 조인 금지
    @Column(name = "receiver_name", nullable = false, length = 100)
    private String receiverName;

    @Column(name = "receiver_zipcode", nullable = false, length = 20)
    private String receiverZipcode;

    @Column(name = "receive_address", nullable = false, length = 255)
    private String receiveAddress;

    // 이력용 FK — 실제 주소는 receive_address 사용
    @Column(name = "address_id")
    private Long addressId;

    // 운송장 등록 전 null
    @Column(name = "tracking_number", length = 100)
    private String trackingNumber;

    // 운송장 등록 전 null
    @Column(name = "carrier", length = 100)
    private String carrier;

    @Enumerated(EnumType.STRING)
    @Column(name = "status_code", nullable = false, length = 50)
    @Builder.Default
    private DeliveryStatus statusCode = DeliveryStatus.READY;

    // 구매 확정 전 null
    @Column(name = "confirmed_at")
    private Timestamp confirmedAt;

    @Column(name = "delivery_memo", columnDefinition = "TEXT")
    private String deliveryMemo;

    @Column(name = "sender_name", nullable = false, length = 100)
    private String senderName;

    @Column(name = "send_address", nullable = false, length = 255)
    private String sendAddress;

    // 재배송 시 원인 반품 ID — 일반 배송이면 null
    @Column(name = "refund_id")
    private Long refundId;

    @CreationTimestamp
    @Column(name = "created", nullable = false, updatable = false)
    private Timestamp created;

    @UpdateTimestamp
    @Column(name = "updated", nullable = false)
    private Timestamp updated;

    // 동시에 두 컬렉션을 fetchJoin 시 MultipleBagFetchException 방지
    @Builder.Default
    @OneToMany(mappedBy = "delivery", cascade = CascadeType.ALL, orphanRemoval = true)
    private Set<DeliveryItem> items = new LinkedHashSet<>();

    @Builder.Default
    @OneToMany(mappedBy = "delivery", cascade = CascadeType.ALL, orphanRemoval = true)
    private Set<DeliveryHistory> histories = new LinkedHashSet<>();
}