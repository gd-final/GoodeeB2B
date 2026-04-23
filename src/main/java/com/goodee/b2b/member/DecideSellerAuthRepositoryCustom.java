package com.goodee.b2b.member;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface DecideSellerAuthRepositoryCustom {

    Page<SellerApplicationListDto> findApplicationsWithFilters(
            Pageable pageable,
            String status,
            String searchKeyword,
            String category
    );

}