package com.goodee.b2b.member;

import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.OneToOne;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MemberSignupRequestDto {
    private String name;
    private String email;
    private String password;
    private String passwordConfirm;
    private String bizNo;
    private String bizName;
    private String bizSector;
    private String bizCeo;
    private String bizAddress;
    private String bizTel;
    private String managerName;
    private String managerPhone;

    // 기본 생성지
    private String zipCode;
    private String address;
    private String addressDetail;
    // 자식 계정 생성 시 필요
    private String parentsEmail;


}
