package com.goodee.b2b.settlement.dto;

import com.goodee.b2b.settlement.enums.SettlementStatus;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@AllArgsConstructor
public class AdminSettlementListDto {

    private Long parentSellerId;
    private String parentSellerName;
    private LocalDateTime settlementDate;
    private long totalSaleAmount;           // 부모 + 자식 합산 매출
    private long settlementAmount;          // 부모 + 자식 합산 정산금
    private SettlementStatus settlementStatus;
    private LocalDateTime paidAt;
}