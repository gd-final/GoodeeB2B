package com.goodee.b2b.member;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SellerApplicationListDto {

    private Long id; // 신청 ID

    // 신청자 기본 정보만
    private String applierName;
    private String applierBizName;

    // 신청 정보
    private String saleCategory;
    private LocalDateTime appliedAt;

    // 상태 정보
    private boolean decided;
    private boolean approved;

    // 상태 표시용 헬퍼 메서드
    public String getStatusText() {
        if (!decided) return "대기중";
        return approved ? "승인" : "반려";
    }

    public String getStatusClass() {
        if (!decided) return "status-pending";
        return approved ? "status-approved" : "status-rejected";
    }
}