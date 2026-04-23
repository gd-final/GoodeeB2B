package com.goodee.b2b.product.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class HomeProductListDto {

    private Long id;
    private String displayName;

    private String categoryCode;
    private String categoryName;

    private String mainImg;

    private Integer price;
}
