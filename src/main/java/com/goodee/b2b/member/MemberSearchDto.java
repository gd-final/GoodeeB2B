package com.goodee.b2b.member;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * [입력 DTO] 회원 검색 조건 (GET 파라미터 바인딩용)
 *
 * 사용처: MemberManagementController.management()
 * null/blank 필드는 QueryDSL 조건에서 무시됨
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MemberSearchDto {

    // 검색어 (택1)
    private String memberName;   // 이름
    private String email;        // 이메일
    private String bizName;      // 사업자명

    // 필터
    private MemberStatus status;  // 회원 상태 (enum 자동 변환)
    private String memberType;    // BUYER / SELLER / BOTH
    private LocalDate joinedFrom; // 가입일 시작
    private LocalDate joinedTo;   // 가입일 종료

    // 특정 회원 포커스 (신고 카드 클릭 시)
    private Long memberId;
}