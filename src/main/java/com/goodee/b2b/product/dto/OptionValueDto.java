package com.goodee.b2b.product.dto;

import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OptionValueDto {

    private Long id;
    private String value;
    private Integer addPrice;
    private Boolean isAvailable;
    private Integer sortNo;
}