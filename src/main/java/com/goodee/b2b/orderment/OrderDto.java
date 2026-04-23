package com.goodee.b2b.orderment;

import com.goodee.b2b.orderment.payment.PaymentMethod;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderDto {

    private Long orderId;
    private Long estimateId;
    private Long productId;

    // 주문자명
    private String buyerName;

    // 상품명
    private String productName;
    private String productDisplayName;
    private String nation;

    // 상품 이미지
    private String productImage;

    // 옵션 요약 문자열
    private String optionSummary;

    // 총 수량
    private Integer quantity;

    // 총 주문 금액
    private Integer totalPrice;

    // 부가세 할인가제외 총가격
    private Integer supplyPrice;

    // 최종 결제 금액
    private Integer finalTotalPrice;

    // 할인 금액
    private Integer salePrice;

    // 부가세
    private Integer vat;

    // 주문자 이메일
    private String buyerEmail;

    // 받는 사람
    private String receiverName;

    // 받는 사람 연락처
    private String receiverPhone;

    // 배송지 주소
    private String receiverAddress;

    // 배송지 상세주소
    private String receiverDetailAddress;

    // 배송 요청사항
    private String deliveryMemo;

    // 결제수단
    private PaymentMethod paymentMethod;

    // 주문 상태
    private String orderStatus;

    // 주문 완료 시각
    private LocalDateTime completedAt;
}
