package com.goodee.b2b.estimate;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface EstimateRepositoryCustom {
    Page<Estimate> searchMyEstimates(String buyerEmail, EstimateSearchDto estimateSearchDto, Pageable pageable);

    Page<Estimate> searchSellerEstimates(String sellerEmail, Long productId, EstimateSearchDto estimateSearchDto, Pageable pageable);
}
