package com.goodee.b2b.member;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MemberChildManageRequestDto {

    private String email;
    private boolean status;
    private boolean buyer;
    private boolean seller;

    private String parentsEmail;
}
