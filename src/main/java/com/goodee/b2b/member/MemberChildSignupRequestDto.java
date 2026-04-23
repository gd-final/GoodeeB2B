package com.goodee.b2b.member;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MemberChildSignupRequestDto {

    private String email;
    private String password;
    private String passwordConfirm;
    private String managerName;
    private String managerPhone;
    private boolean buyer;
    private boolean seller;
    private String parentsEmail;

}
