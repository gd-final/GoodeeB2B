package com.goodee.b2b.member;

import com.goodee.b2b.member.MemberStatus;
import com.querydsl.core.annotations.QueryProjection;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
public class MemberApprovalDetailDto {

    // 회원 정보
    private final Long id;
    private final String name;
    private final String email;
    private final String managerName;
    private final String managerPhone;
    private final String nation;

    // 사업자 정보
    private final String bizNo;
    private final String bizName;
    private final String bizCeo;
    private final String bizSector;
    private final String bizAddress;
    private final String bizTel;

    // 상태/시간
    private final MemberStatus status;
    private final LocalDateTime created;
    private final LocalDateTime updated;

    @QueryProjection
    public MemberApprovalDetailDto(Long id, String name, String email,
                                   String managerName, String managerPhone, String nation,
                                   String bizNo, String bizName, String bizCeo,
                                   String bizSector, String bizAddress, String bizTel,
                                   MemberStatus status,
                                   LocalDateTime created, LocalDateTime updated) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.managerName = managerName;
        this.managerPhone = managerPhone;
        this.nation = nation;
        this.bizNo = bizNo;
        this.bizName = bizName;
        this.bizCeo = bizCeo;
        this.bizSector = bizSector;
        this.bizAddress = bizAddress;
        this.bizTel = bizTel;
        this.status = status;
        this.created = created;
        this.updated = updated;
    }
}