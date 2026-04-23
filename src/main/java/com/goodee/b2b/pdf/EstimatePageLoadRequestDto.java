package com.goodee.b2b.pdf;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EstimatePageLoadRequestDto {
    private String companyName;
    private String managerName;
    private String email;
    private String phone;
    private String quoteDate;
    private String scheduleAt;
    private String requestNote;
    private boolean multiDelivery;

    private Integer discountRate;

    private Integer totalSupplyPrice;
    private Integer totalVatPrice;
    private Integer totalPrice;
    private Integer finalTotalPrice;

    private List<EstimatePageLoadRowDto> rows;
}
