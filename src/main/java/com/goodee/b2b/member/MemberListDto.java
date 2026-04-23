package com.goodee.b2b.member;

import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

/**
 * [출력 DTO] 오른쪽 회원 테이블 렌더용
 *
 * 사용처: MemberManagementService.searchMembers()
 * Member 엔티티의 민감 필드(password, verifyCode) 제외한 안전한 필드만 노출
 */
@Getter
@Builder
public class MemberListDto {

    private final Long id;
    private final String name;
    private final String email;
    private final String bizName;
    private final String bizNo;
    private final String managerName;
    private final MemberStatus status;
    private final LocalDateTime created;

    public static MemberListDto from(Member m) {
        return MemberListDto.builder()
                .id(m.getId())
                .name(m.getName())
                .email(m.getEmail())
                .bizName(m.getBizName())
                .bizNo(m.getBizNo())
                .managerName(m.getManagerName())
                .status(m.getStatus())
                .created(m.getCreated())
                .build();
    }
}