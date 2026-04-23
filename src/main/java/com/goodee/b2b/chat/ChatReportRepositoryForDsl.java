package com.goodee.b2b.chat;


import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;

import java.util.List;

public interface ChatReportRepositoryForDsl {
    Slice<ChatReportItemResponseDto> getUnAssignedReports(Long memberId, Pageable pageable);
    Slice<ChatReportItemResponseDto> getMyReports(Long memberId, Pageable pageable);
}
