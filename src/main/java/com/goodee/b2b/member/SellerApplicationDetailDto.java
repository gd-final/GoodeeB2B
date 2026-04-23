package com.goodee.b2b.member;

import com.goodee.b2b.file.FileResponseDto;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SellerApplicationDetailDto {

    private Long id; // 신청 ID

    // 신청자 상세 정보
    private Long applierId;
    private String applierEmail;
    private String applierName;
    private String applierBizNo;
    private String applierBizName;
    private String applierBizCeo;
    private String applierBizSector;
    private String applierBizAddress;
    private String applierBizTel;
    private String applierManagerName;
    private String applierManagerPhone;

    // 신청 정보
    private String saleCategory;
    private LocalDateTime appliedAt;

    // 첨부 파일 정보
    private List<FileResponseDto> attachments;

    // 처리 정보
    private boolean decided;
    private boolean approved;
    private String reason;
    private LocalDateTime processedAt;

    // 처리자 정보
    private Long deciderId;
    private String deciderName;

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