package com.goodee.b2b.product.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ProductListDto {

    // 상품 기본 정보
    private Long id;
    private String name;
    private Integer price;
    private String categoryCode;
    private String categoryName;

    private String mainImg;

    // 서버 기준,회원 benefit
    private Integer discountRate;
    // 서버 기준,최종 가격
    private Integer finalPrice;
    private boolean wished;

}
