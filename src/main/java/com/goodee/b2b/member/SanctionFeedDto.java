package com.goodee.b2b.member;

import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

/**
 * [출력 DTO] 왼쪽 신고 패널의 제재 이력 피드 카드용
 *
 * 사용처: MemberManagementService.getRecentSanctions()
 * SanctionHistory + 대상 회원 정보 추출 (Lazy 접근 방지)
 *
 * "제재 건별로" 카드를 나열하는 피드 구조.
 * 한 회원이 여러 번 제재받으면 여러 카드로 나옴.
 */
@Getter
@Builder
public class SanctionFeedDto {

    // 제재 이력 정보
    private final Long historyId;
    private final SanctionLevel sanctionLevel;
    private final String sanctionLevelDesc;
    private final String reason;
    private final String faultPosition;
    private final String revokeAuth;
    private final LocalDateTime releaseDate;
    private final boolean complained;
    private final LocalDateTime createdAt;

    // 대상 회원 정보
    private final Long memberId;
    private final String memberName;
    private final String memberEmail;
    private final String bizName;

    public boolean isReleasable() {
        if (complained) return false;
        return true;
    }

    public String getStatusLabel() {
        if (complained) return "해제됨";
        return "진행중";
    }

    public static SanctionFeedDto from(SanctionHistory sh) {
        Member m = sh.getSanction().getMember();
        return SanctionFeedDto.builder()
                .historyId(sh.getId())
                .sanctionLevel(sh.getSanctionLevel())
                .sanctionLevelDesc(sh.getSanctionLevel() != null
                        ? sh.getSanctionLevel().getDescription() : null)
                .reason(sh.getReason())
                .faultPosition(sh.getFaultPosition())
                .revokeAuth(sh.getRevokeAuth())
                .releaseDate(sh.getReleaseDate())
                .complained(sh.isComplained())
                .createdAt(sh.getCreatedAt())
                .memberId(m.getId())
                .memberName(m.getName())
                .memberEmail(m.getEmail())
                .bizName(m.getBizName())
                .build();
    }
}