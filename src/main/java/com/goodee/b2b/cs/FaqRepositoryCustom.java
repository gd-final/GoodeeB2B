package com.goodee.b2b.cs;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface FaqRepositoryCustom {
    Page<FaqListDto> findFaq(String tag, String searchType, String keyword, Pageable pageable);
}
