package com.goodee.b2b.product.dto;

import com.goodee.b2b.file.FileResponseDto;
import com.goodee.b2b.product.ProductStatus;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
public class ProductManagementListDto {

    private final Long id;
    private final String name;
    private final String displayName;
    private final Integer price;
    private final ProductStatus productStatus;
    private final String categoryName;
    private final String sellerName;
    private final String bizName;
    private final LocalDateTime created;

    @Setter
    private String mainImg;

    // QueryDSL Projections.constructor() 용 — mainImg 제외
    public ProductManagementListDto(Long id, String name, String displayName, Integer price,
                                    ProductStatus productStatus, String categoryName,
                                    String sellerName, String bizName, LocalDateTime created) {
        this.id = id;
        this.name = name;
        this.displayName = displayName;
        this.price = price;
        this.productStatus = productStatus;
        this.categoryName = categoryName;
        this.sellerName = sellerName;
        this.bizName = bizName;
        this.created = created;
    }

    // 요청온 견적서 갯수
    @Setter
    private Long requestedEstimateCount;


}