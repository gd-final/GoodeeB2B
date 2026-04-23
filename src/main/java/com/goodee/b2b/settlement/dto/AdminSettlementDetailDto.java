package com.goodee.b2b.settlement.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@AllArgsConstructor
public class AdminSettlementDetailDto {

    private Long parentSellerId;
    private String parentSellerName;
    private LocalDateTime settlementDate;

    // 계좌 정보 (부모 계정 기준)
    private String bankName;
    private String accountNumber;

    // 합산 요약
    private long totalSaleAmount;
    private long commissionFee;
    private long adFee;
    private long gradeDiscount;
    private long refundDeduction;
    private long settlementAmount;

    // 판매자별 소계
    private List<AdminSettlementSubDto> subList;

    private int adjustmentAmount;
    private String adjustmentMemo;
    private LocalDateTime adjustedAt;
}