package com.goodee.b2b.product.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QuantityPriceTierDto {
    private Integer tier;       // 구간 번호
    private Integer minQty;     // 구간 최소
    private Integer maxQty;     // 구간 최대
    private Integer unitPrice;  // 단가
}