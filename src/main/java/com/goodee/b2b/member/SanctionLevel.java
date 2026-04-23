package com.goodee.b2b.member;

public enum SanctionLevel {

    WARNING("경고"),
    SUSPEND_TARGET_3("해당 계정 3일 정지"),
    SUSPEND_TARGET_5("해당 계정 5일 정지"),
    SUSPEND_TARGET_7("해당 계정 7일 정지"),
    SUSPEND_TARGET_14("해당 계정 14일 정지"),
    SUSPEND_TARGET_30("해당 계정 30일 정지"),
    SUSPEND_TARGET_90("해당 계정 90일 정지"),
    SUSPEND_TARGET_180("해당 계정 180일 정지"),
    SUSPEND_TARGET_365("해당 계정 365일 정지"),
    SUSPEND_ALL_3("전체 계정 3일 정지"),
    SUSPEND_ALL_5("전체 계정 5일 정지"),
    SUSPEND_ALL_7("전체 계정 7일 정지"),
    SUSPEND_ALL_14("전체 계정 14일 정지"),
    SUSPEND_ALL_30("전체 계정 30일 정지"),
    SUSPEND_ALL_90("전체 계정 90일 정지"),
    SUSPEND_ALL_180("전체 계정 180일 정지"),
    SUSPEND_ALL_365("전체 계정 365일 정지"),
    REVOKE_TARGET_SELLER("해당 계정 판매자 권한 회수"),
    REVOKE_TARGET_BUYER("해당 계정 구매자 권한 회수"),
    REVOKE_ALL_SELLER("전체 계정 판매자 권한 회수"),
    REVOKE_ALL_BUYER("전체 계정 구매자 권한 회수"),

    SUSPEND_FOREVER("영구정지");

    private final String description;

    SanctionLevel(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }
}

