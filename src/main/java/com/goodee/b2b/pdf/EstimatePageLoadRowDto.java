package com.goodee.b2b.pdf;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EstimatePageLoadRowDto {
    private String name;
    private Integer quantity;
    private Integer unitPrice;
    private Integer optionAddPrice;
    private Integer supplyPrice;
    private Integer vatPrice;
    private Integer totalPrice;
}
