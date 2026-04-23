package com.goodee.b2b.product.dto;

import lombok.*;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductOptionDto {

    private Long id;
    private List<Long> optionValueIds;
    private Integer addPrice;
    private Boolean isAvailable;
}