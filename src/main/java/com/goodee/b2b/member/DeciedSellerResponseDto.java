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
public class DeciedSellerResponseDto {

    private boolean applied;

    private String result;
    private String reason;
    private Long applicationId;
    private String saleCategory;
    private LocalDateTime appliedAt;
    private List<FileResponseDto> attachments;

    private LocalDateTime processedAt;
    private String deciderName;

    // 상태 표시용 헬퍼 메서드
    public String getStatusText() {
        switch (result) {
            case "PENDING": return "심사 중";
            case "APPROVED": return "승인됨";
            case "REJECTED": return "반려됨";
            default: return "미신청";
        }
    }

    public String getStatusClass() {
        switch (result) {
            case "PENDING": return "badge--blue";
            case "APPROVED": return "badge--green";
            case "REJECTED": return "badge--red";
            default: return "badge--gray";
        }
    }

}
