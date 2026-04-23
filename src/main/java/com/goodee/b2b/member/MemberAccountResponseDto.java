package com.goodee.b2b.member;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MemberAccountResponseDto {

    private Long id;
    private String bankName;
    private String bankCode;
    private String ownerName;
    private String accountNumber;
    private boolean primary;
}
