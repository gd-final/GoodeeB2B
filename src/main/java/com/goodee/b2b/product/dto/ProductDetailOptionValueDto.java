package com.goodee.b2b.product.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProductDetailOptionValueDto {
    private Long valueId;
    private String value;
    private Integer addPrice;
    private Integer sortNo;
}