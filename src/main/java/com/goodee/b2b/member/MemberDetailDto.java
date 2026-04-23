package com.goodee.b2b.member;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 회원 상세 페이지 전용 DTO.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MemberDetailDto {

    // 기본 정보
    private Long id;
    private String name;
    private String email;
    private String bizNo;
    private String bizName;
    private String bizSector;
    private String bizCeo;
    private String bizAddress;
    private String bizTel;
    private String managerName;
    private String managerPhone;
    private String nation;
    private MemberStatus status;
    private LocalDateTime created;
    private LocalDateTime updated;

    // 권한
    private String authorityName;

    // 등급
    private String buyerGradeName;
    private String sellerGradeName;

    // 자식 계정
    private List<ChildMemberDto> childMembers;

    // 제재 이력 (부모+자식 통합)
    private List<SanctionHistoryDto> sanctionHistories;

    // 제재 요약 (전체 합산)
    private int warningCount;
    private int suspendDays;
    private int buyerFault;
    private int sellerFault;

    // 계정별 제재 카운트 (JS 필터링용)
    private Map<Long, SanctionCountDto> sanctionCountByMember;
}