package com.goodee.b2b.product.dto;

import com.querydsl.core.annotations.QueryProjection;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class ProductListQueryDto {

    private Long id;
    private String name;
    private Integer price;
    private String categoryCode;
    private String categoryName;
    private Integer discountRate;
    private Integer finalPrice;
    private String mainImg;

    @QueryProjection
    public ProductListQueryDto(Long id, String name, Integer price,
                               String categoryCode, String categoryName,
                               Integer discountRate, Integer finalPrice,
                               String mainImg) {
        this.id = id;
        this.name = name;
        this.price = price;
        this.categoryCode = categoryCode;
        this.categoryName = categoryName;
        this.discountRate = discountRate;
        this.finalPrice = finalPrice;
        this.mainImg = mainImg;
    }
}
