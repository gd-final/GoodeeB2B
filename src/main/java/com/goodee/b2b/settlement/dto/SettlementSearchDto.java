package com.goodee.b2b.settlement.dto;

import com.goodee.b2b.settlement.enums.SettlementStatus;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
public class SettlementSearchDto {

    private LocalDateTime startDate;
    private LocalDateTime endDate;

    private SettlementStatus status;

    private String productName;

    private Integer minSaleAmount;
    private Integer maxSaleAmount;

    private Integer minSettlementAmount;
    private Integer maxSettlementAmount;

    private String sellerName; // 부모 계정만 사용

    private int page = 0;
    private int size = 10;
}