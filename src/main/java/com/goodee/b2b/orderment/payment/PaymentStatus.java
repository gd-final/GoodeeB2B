package com.goodee.b2b.orderment.payment;

public enum PaymentStatus {
    READY,              // 결제 생성됨
    WAITING_DEPOSIT,    // 계좌입금 대기
    COMPLETED,          // 결제 완료
    PARTIALLY_CANCELED, // 부분 취소
    CANCELED,           // 전체 취소
    FAILED,             // 결제 실패
    EXPIRED             // 입금기한 만료
}
