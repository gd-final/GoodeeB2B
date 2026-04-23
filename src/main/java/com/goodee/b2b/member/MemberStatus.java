package com.goodee.b2b.member;

public enum MemberStatus {
    // 계정 상태 Enum
    ACTIVE,
    PENDING_EMAIL,
    PENDING_APPROVAL,
    REJECTED,
    SUSPENDED,
    DORMANT,
    LOCKED,

    // 기타 Enum
    // 판매자 권한 신청
    APPLIED,
    REJECTED_APPLIED,
    PENDING_APPLIED,
    // 판매자 권한 승인
    GRANTED,
    // 그 외 기록용(부모 -> 자식 || 본인)
    AUTO_SUCCESSED
}
