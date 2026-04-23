package com.goodee.b2b.member;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SellerApplicationDecisionRequestDto {

    private Long applicationId; // 신청 ID
    private boolean approved; // 승인 여부 (true: 승인, false: 반려)
    private String reason; // 반려 사유
}