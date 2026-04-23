package com.goodee.b2b.portOne;

import com.goodee.b2b.orderment.OrderItemRequestDto;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import com.goodee.b2b.orderment.OrderDeliveryRequestDto;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PaymentCompleteRequest {

    private String paymentId; // 포트원/PG 결제 ID
    private Long estimateId; // 어떤 견적에서 생성된 주문인지
    private Integer amount; // 결제 요청 금액

//    private String receiverName; // 수령인
//    private String receiverPhone; // 수령인 연락처
//    private String receiverZip; // 우편번호
//    private String receiverAddress; // 기본주소
//    private String receiverDetailAddress; // 상세주소
//    private String deliveryMemoType; // 배송메모 타입
//    private String deliveryMemo; // 배송메모

    private String paymentMethod; // CARD, BANK_TRANSFER, VIRTUAL_ACCOUNT

    private String gatewayTransactionId; // 고객사 거래번호 / merchant uid
    private String gatewayProvider; // PG사/결제대행사명 (예: NHN_KCP)
    private String currency; // 통화코드, 기본 KRW

    private String bankName; // 실시간계좌이체/가상계좌 관련 은행명
    private String depositorName; // 직접 입금자명

    private String virtualAccountBankName; // 직접입금용 은행명
    private String virtualAccountNumber; // 직접입금용 계좌번호
    private String virtualAccountHolder; // 직접입금용 예금주명
    private LocalDateTime depositDueAt; // 직접입금 마감 시각

    private Boolean agreedToOrder; // 주문 동의 여부
    private List<OrderItemRequestDto> items; // 주문 상품 목록
    private List<OrderDeliveryRequestDto> deliveries;
}
