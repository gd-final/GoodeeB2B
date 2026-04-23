package com.goodee.b2b.delivery.enums;

public enum DeliveryStatus {
    READY,
    PREPARED,
    ACCEPTED,
    DELIVERED,
    RETURNED,           // 우체국 반송
    REFUND_IN_PROGRESS, // 반품 진행중
    REFUNDED            // 반품 완료
}