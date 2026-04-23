package com.goodee.b2b.product.dto;

import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProductDetailOptionGroupDto {
    private Long groupId;
    private String groupName;
    private Integer sortNo;
    private List<ProductDetailOptionValueDto> values;
}