package com.goodee.b2b.product.dto;

import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProductDetailOptionCombinationDto {
    private Long combinationId;
    private List<Long> optionValueIds;
    private String optionName;
    private Integer addPrice;
    private Integer salePrice;
    private Boolean available;
}