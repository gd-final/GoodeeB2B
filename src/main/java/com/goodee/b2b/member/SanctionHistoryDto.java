package com.goodee.b2b.member;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SanctionHistoryDto {

    private Long id;
    private SanctionLevel sanctionLevel;
    private String sanctionLevelDesc;
    private String reason;
    private String faultPosition;
    private String revokeAuth;
    private LocalDateTime releaseDate;
    private boolean complained;
    private String deciderName;
    private LocalDateTime createdAt;

    // 대상 회원 식별 (부모+자식 통합 조회용)
    private Long targetMemberId;
    private String targetMemberName;
    private String targetMemberEmail;

    public static SanctionHistoryDto from(SanctionHistory h) {
        Member target = h.getSanction() != null ? h.getSanction().getMember() : null;

        return SanctionHistoryDto.builder()
                .id(h.getId())
                .sanctionLevel(h.getSanctionLevel())
                .sanctionLevelDesc(h.getSanctionLevel() != null ? h.getSanctionLevel().getDescription() : null)
                .reason(h.getReason())
                .faultPosition(h.getFaultPosition())
                .revokeAuth(h.getRevokeAuth())
                .releaseDate(h.getReleaseDate())
                .complained(h.isComplained())
                .deciderName(h.getDecider() != null ? h.getDecider().getName() : null)
                .createdAt(h.getCreatedAt())
                .targetMemberId(target != null ? target.getId() : null)
                .targetMemberName(target != null ? target.getName() : null)
                .targetMemberEmail(target != null ? target.getEmail() : null)
                .build();
    }
}