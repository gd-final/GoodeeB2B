package com.goodee.b2b.member;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MemberDestinationRequestDto {

    // 부모계정 배송지 업데이트용 필드
    // 부모계정 자식 배송지 제어용 필드
    private Long id;

    private String title;
    private String zipCode;
    private String address;
    private String addressDetail;

    // 부모계정 자식 배송지 제어용 필드
    private Long targetId;
    private Long controllerId;
    private String targetEmail;
    private String controllerEmail;
}
