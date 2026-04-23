package com.goodee.b2b.cs;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface InquiryRepositoryCustom {
    Page<Inquiry> findInquiryList(Long memberId, String type, String status, String searchType, String keyword, Pageable pageable);
}
