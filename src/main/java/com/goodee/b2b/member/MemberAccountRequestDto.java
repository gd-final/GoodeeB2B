package com.goodee.b2b.member;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MemberAccountRequestDto {

    private String bankName;
    private String bankCode;
    private String accountNumber;
    private String ownerName;
}
