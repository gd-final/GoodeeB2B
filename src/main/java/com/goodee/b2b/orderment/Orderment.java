package com.goodee.b2b.orderment;

import com.goodee.b2b.orderment.payment.PaymentMethod;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.sql.Timestamp;

@Entity
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Table(name = "orderment")
public class Orderment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long orderId;

    // 견적 ID
    @Column(name = "estimate_id", nullable = false)
    private Long estimateId;

    // 구매자 ID
    @Column(name = "buyer_id", nullable = false)
    private Long buyerId;

    // 판매자 ID
    @Column(name = "seller_id", nullable = false)
    private Long sellerId;

    // 상품 ID
    @Column(name = "product_id", nullable = false)
    private Long productId;

    // 상품명
    @Column(name = "product_name", nullable = false, length = 255)
    private String productName;

    @Column(name = "product_display_name", nullable = false, length = 255)
    private String productDisplayName;

    @Column(nullable = false, length = 5)
    private String nation;

    // 주문 당시 상품 이미지 스냅샷
    @Column(name = "product_image", length = 500)
    private String productImage;

    // 옵션 요약
    @Column(name = "option_summary", columnDefinition = "TEXT")
    private String optionSummary;

    // 총 주문 수량
    @Column(name = "quantity", nullable = false)
    private Integer quantity;

    // 기본 단가
    @Column(name = "base_unit_price", nullable = false)
    private Integer baseUnitPrice;

    // 옵션 추가금액
    @Column(name = "option_add_price")
    private Integer optionAddPrice;

    // 총 상품 금액(공급가 기준)
    @Column(name = "supply_price", nullable = false)
    private Integer supplyPrice;

    // 부가세
    @Column(name = "vat", nullable = false)
    private Integer vat;

    // 회원 할인 금액
    @Column(name = "sale_price")
    private Integer salePrice;

    // 최종 결제 금액
    @Column(name = "final_total_price", nullable = false)
    private Integer finalTotalPrice;

    // 주문서 우측 요약에서 사용한 총 결제 금액
    @Column(name = "total_price", nullable = false)
    private Integer totalPrice;

    // 옵션 상세 전체 JSON 스냅샷
    @Column(name = "snapshot_items", columnDefinition = "JSON")
    private String snapshotItems;

    // 주문자명
    @Column(name = "buyer_name", nullable = false, length = 100)
    private String buyerName;

    // 판매자명
    @Column(name = "seller_name", nullable = false, length = 100) // 오타 수정 sellerName_name -> seller_name !
    private String sellerName;

    // 회사명
    @Column(name = "company_name", length = 255)
    private String companyName;

    // 주문자 이메일
    @Column(name = "buyer_email", length = 255)
    private String buyerEmail;

    // 주문자 연락처
    @Column(name = "buyer_phone", length = 20)
    private String buyerPhone;

    // 계좌이체 or 카드결제
    @Enumerated(EnumType.STRING)
    @Column(name = "payment_method", nullable = false)
    private PaymentMethod paymentMethod;

    // 계좌이체 선택 시 은행명
    @Column(name = "bank_name", length = 100)
    private String bankName;

    // 계좌이체 선택 시 입금자명
    @Column(name = "depositor_name", length = 100)
    private String depositorName;

    // 포트원 결제 ID
    @Column(name = "payment_id", length = 255)
    private String paymentId;

    @Enumerated(EnumType.STRING)
    @Column(name = "order_status", nullable = false)
    private OrderStatus orderStatus;

    // 주문 완료 시각
    @Column(name = "completed_at", nullable = false)
    private Timestamp completedAt;
}