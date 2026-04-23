package com.goodee.b2b.utils.scheduler;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum StaticScheduler {

    SETTLE_PAYMENT(
        "important",
        "settlePayment",
        "settlePaymentTrigger",
        "SETTLE_PAYMENT",
        "BOOT-INIT-SETTLE-PAYMENT",
        "0 40 11 10 * ?",
        5,
        true
    ),

    GRADE_UPDATE(
            "important",
            "gradeUpdate",
            "gradeUpdateTrigger",
            "GRADE_UPDATE",
            "BOOT-INIT-GRADE-UPDATE",
            "0 0 2 1 1,4,7,10 ?",  // 매 분기 첫날 (1월, 4월, 7월, 10월) 새벽 2시..?
            5,
            true
    ),
    // 주문상태 변환
    ORDER_DELIVERY_STATUS_SYNC(
    "important",
            "orderDeliveryStatusSync",
            "orderDeliveryStatusSyncTrigger",
            "ORDER_DELIVERY_STATUS_SYNC",
            "BOOT-INIT-ORDER-DELIVERY-STATUS-SYNC",
            "0 0/32 * * * ?",
            5,
            false
    ),

    // 매월 1일 00:00, 지난 달 정산을 대기 → 처리중 전환
    SETTLE_PROCESSING(
            "important",
            "settleProcessing",
            "settleProcessingTrigger",
            "SETTLE_PROCESSING",
            "BOOT-INIT-SETTLE-PROCESSING",
            "0 0 0 1 * ?",
            5,
            true
    ),

    // 매월 10일 00:00, 지난 달 정산을 완료 전환 + 판매자 알림
    SETTLE_COMPLETE(
            "important",
            "settleComplete",
            "settleCompleteTrigger",
            "SETTLE_COMPLETE",
            "BOOT-INIT-SETTLE-COMPLETE",
            "0 0 0 10 * ?",
            5,
            true
    );



    private final String jobGroup;
    private final String jobName;
    private final String triggerName;
    private final String domainType;
    private final String targetId;
    private final String cronExpression;
    private final int maxRetryCount;
    private final boolean active;
}
