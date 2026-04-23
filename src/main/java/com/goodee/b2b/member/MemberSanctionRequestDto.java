package com.goodee.b2b.member;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class MemberSanctionRequestDto {

    private Long targetMemberId;
    private Member targetMember;

    private Long reporterMemberId;
    private Member reporterMember;

    private Long adminMemberId;
    private Member adminMember;

    private String faultPosition;
    private SanctionLevel sanctionLevel;
    private String reason;

}
