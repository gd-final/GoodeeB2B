package com.goodee.b2b.member;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class MemberResponseDto {

    private String email;
    private String name;

    private String bizNo;
    private String bizName;
    private String bizCeo;
    private String bizSector;
    private String bizAddress;
    private String bizTel;

    private String managerName;
    private String managerPhone;

    private MemberStatus status;
    private BuyerGrade buyerGrade;
    private SellerGrade sellerGrade;
    // 사전적 차단 컨트롤러에 접근할 때 말고 마이페이지 등에서 확인용
    private boolean buyer;
    private boolean seller;
    private boolean admin;

    private String parentsEmail;

    private List<MemberAccountResponseDto> accounts;
    private List<MemberDestinationResponseDto> addresses;
    private List<MemberResponseDto> childs;


}
