package com.goodee.b2b.chat;

public enum InquiryType {
    // 구매
    PURCHASE("구매 문의"),
    // 환불
    REFUND("환불 문의"),
    // 거래 분쟁
    DISPUTE("분쟁 중재"),
    // 판매
    SALE("판매 문의"),
    // 채팅 상대 신고
    REPORT("신고"),
    // 결제
    PAYMENT("결제 문의"),
    // 정산
    SETTLE("정산 문의"),
    // 권한
    ROLE("권한 문의"),
    // 배송
    DELIVERY("배송 문의"),
    // 시스템, 기술(업로드 등)
    SYSTEM("시스템/기술 문의"),
    // 기타
    OTHERS("기타 문의"),

    // 문의 아님
    NOT_INQUIRY("문의 아님");

    private final String description;

    InquiryType(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }
}
