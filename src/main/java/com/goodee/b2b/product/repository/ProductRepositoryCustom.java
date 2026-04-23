package com.goodee.b2b.product.repository;

import com.goodee.b2b.product.dto.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface ProductRepositoryCustom {
    Page<ProductListQueryDto> searchProducts(
            ProductSearchDto searchDto,
            Pageable pageable,
            Integer discountRate


    );
    Optional<ProductDto2> findProductById(Long productId);

    List<ProductListDto> findSimilarAdProducts(Long productId, String categoryCode);

    // 관리자, 판매자 상품 목록 검색
    Page<ProductManagementListDto> searchMyProducts(
            List<Long> sellerIds,
            ProductManagementSearchDto searchDto,
            Pageable pageable
    );

    // 판매자별 상품 상태별 개수 조회
    Map<String, Long> countByStatus(List<Long> sellerIds);


}
