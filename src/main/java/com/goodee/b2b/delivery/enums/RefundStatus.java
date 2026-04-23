package com.goodee.b2b.delivery.enums;

public enum RefundStatus {
    REQUESTED,     // 반품 신청
    COLLECTING,    // 회수 운송장 등록 → 회수중
    REVIEWING,     // 회수 완료 → 검토중
    APPROVED,      // 환불 완료
    REJECTED,      // 반려
    RE_DELIVERING, // 재배송 (반려 후 구매자 선택)
    DISPOSED       // 폐기 (반려 후 구매자 선택)
}