package com.goodee.b2b.orderment.payment;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.sql.Timestamp;

@Getter
@AllArgsConstructor
public class AdminRefundListDto {
    private Long refundId;
    private Long ordermentId;
    private String buyerName;
    private String sellerName;
    private String productName;
    private Integer refundAmount;
    private PaymentMethod paymentMethod;
    private String paymentId;          // 포트원 결제 ID (팀원 환불 호출용)
    private String refundState;        // PENDING / COMPLETED -> 환불 상태 (배송 반품 상태랑은 다른거)
    private Timestamp approvedAt;      // 반품 승인일
}