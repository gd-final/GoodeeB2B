package com.goodee.b2b.settlement.dto;

import com.goodee.b2b.settlement.enums.SettlementStatus;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@AllArgsConstructor
public class SettlementListDto {

    private Long settlementId;
    private String sellerName;
    private int totalSaleAmount;
    private int settlementAmount;   // total_sale_amount - commission_fee - ad_fee - grade_discount - refund_deduction
    private SettlementStatus settlementStatus;
    private LocalDateTime settlementDate;
    private LocalDateTime paidAt;
}