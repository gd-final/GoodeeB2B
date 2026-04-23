package com.goodee.b2b.member;

import com.goodee.b2b.member.MemberStatus;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class MemberApprovalSearchDto {

    private String name;        // 회원명
    private String bizName;     // 사업자명
    private String bizNo;       // 사업자등록번호

    private MemberStatus status;
}