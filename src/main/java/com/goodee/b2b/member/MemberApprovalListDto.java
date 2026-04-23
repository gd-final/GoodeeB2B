package com.goodee.b2b.member;

import com.goodee.b2b.member.MemberStatus;
import com.querydsl.core.annotations.QueryProjection;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
public class MemberApprovalListDto {

    private final Long id;
    private final String name;
    private final String email;
    private final String bizName;
    private final String bizNo;
    private final MemberStatus status;
    private final LocalDateTime created;

    @QueryProjection
    public MemberApprovalListDto(Long id, String name, String email,
                                 String bizName, String bizNo,
                                 MemberStatus status, LocalDateTime created) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.bizName = bizName;
        this.bizNo = bizNo;
        this.status = status;
        this.created = created;
    }
}