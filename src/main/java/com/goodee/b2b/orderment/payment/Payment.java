package com.goodee.b2b.orderment.payment;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "payment")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long paymentId;

    @Column(name = "order_id", nullable = false)
    private Long orderId;

    // 결제 수단 계좌(실시간, 무통장) or 카드
    // 무통장은 시간남으면
    @Enumerated(EnumType.STRING)
    @Column(name = "payment_method", nullable = false, length = 30)
    private PaymentMethod paymentMethod;

    // 결제상태
    @Enumerated(EnumType.STRING)
    @Column(name = "payment_status", nullable = false, length = 30)
    private PaymentStatus paymentStatus;

    // 실제 결제금액
    @Column(name = "paid_amount", nullable = false)
    private Integer paidAmount;

    // 공급가액
    @Column(name = "supply_price")
    private Integer supplyPrice;

    // 부가세
    @Column(name = "vat")
    private Integer vat;

    // 최종 할인가
    @Column(name = "sale_price")
    private Integer salePrice;

    // 통화코드(해외결제 생각해서 남겨만둠)
    @Column(name = "currency", nullable = false, length = 10)
    @Builder.Default
    private String currency = "KRW";

    // 결제 승인 시각
    @Column(name = "approved_at")
    private LocalDateTime approvedAt;

    // 결제대행사/PG사명 (예: NHN_KCP)
    @Column(name = "gateway_provider", length = 50)
    private String gatewayProvider;

    // 고객사 거래번호(고객사에서 관리하는 고유 거래번호, PG사에 전달되는 값)
    @Column(name = "gateway_transaction_id", length = 100)
    private String gatewayTransactionId;

    // PG/포트원 결제 고유 ID
    @Column(name = "gateway_payment_id", length = 255)
    private String gatewayPaymentId;

    // 전체 취소 금액
    @Column(name = "cancel_total_amount", nullable = false)
    @Builder.Default
    private Integer cancelTotalAmount = 0;

    // 부분 취소금액
    @Column(name = "cancel_partial_amount", nullable = false)
    @Builder.Default
    private Integer cancelPartialAmount = 0;

    // 계좌결제용 은행명
    @Column(name = "virtual_account_bank_name", length = 100)
    private String virtualAccountBankName;

    // 계좌결제용 입금 계좌번호
    @Column(name = "virtual_account_number", length = 100)
    private String virtualAccountNumber;

    // 계좌 예금주명
    @Column(name = "virtual_account_holder", length = 100)
    private String virtualAccountHolder;

    // 실제 입금자명
    @Column(name = "depositor_name", length = 100)
    private String depositorName;

    // 입금 마감 시각
    @Column(name = "deposit_due_at")
    private LocalDateTime depositDueAt;

    // 실제 입금 시각
    @Column(name = "deposited_at")
    private LocalDateTime depositedAt;

    // 입금 확인 처리자(관리자)
    @Column(name = "payment_confirmed_by", length = 100)
    private String paymentConfirmedBy;

    // 결제/입금 관련 메모
    // 사용 예시
    /* ex)
    무통장입금 확인 메모
    2026-04-09 10:12 김철수 명의 입금 확인
    입금자명 불일치
    주문자명과 달라 전화 확인 후 승인
    부분취소 사유
    옵션 품절로 5,000원 부분 환불
    수동 처리 기록
    PG 응답 지연으로 관리자 수동 완료 처리
    증빙 관련 메모
    세금계산서 별도 발행 요청
     */
    @Column(name = "payment_memo", columnDefinition = "TEXT")
    private String paymentMemo;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt; // 결제 레코드 생성 시각
}
