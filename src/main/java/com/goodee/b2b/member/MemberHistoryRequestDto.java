package com.goodee.b2b.member;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MemberHistoryRequestDto {

    private String targetColumn;
    private String beforeValue;
    private String afterValue;
    @Builder.Default
    private MemberStatus propose = MemberStatus.AUTO_SUCCESSED;
    @Builder.Default
    private String description = "자동 승인";
}
