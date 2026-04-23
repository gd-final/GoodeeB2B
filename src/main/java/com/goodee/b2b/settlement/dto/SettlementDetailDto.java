package com.goodee.b2b.settlement.dto;

import com.goodee.b2b.settlement.enums.DisputeStatus;
import com.goodee.b2b.settlement.enums.ReceiptType;
import com.goodee.b2b.settlement.enums.SettlementStatus;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@AllArgsConstructor
public class SettlementDetailDto {
    private Long settlementId;
    private Long sellerId;
    private String sellerName;

    private String bankName;
    private String accountNumber;

    // 매출 및 차감 항목
    private int totalSaleAmount;
    private int commissionFee;
    private int adFee;
    private int gradeDiscount;
    private int refundDeduction;
    private int settlementAmount;

    private SettlementStatus settlementStatus;
    private LocalDateTime settlementDate;
    private LocalDateTime paidAt;

    // 주문 목록
    private List<SettlementItemDto> items;

    private DisputeStatus latestDisputeStatus;

    private int adjustmentAmount;
    private String adjustmentMemo;
    private LocalDateTime adjustedAt;

    /**
     * QueryDSL용 생성자 (Repository에서 사용)
     */
    public SettlementDetailDto(Long settlementId, Long sellerId, String sellerName,
                               int totalSaleAmount, int commissionFee, int adFee,
                               int gradeDiscount, int refundDeduction, int adjustmentAmount,
                               int settlementAmount, SettlementStatus settlementStatus,
                               LocalDateTime settlementDate, LocalDateTime paidAt,
                               String adjustmentMemo, LocalDateTime adjustedAt) {
        this.settlementId = settlementId;
        this.sellerId = sellerId;
        this.sellerName = sellerName;
        this.bankName = null; // Service에서 설정
        this.accountNumber = null; // Service에서 설정
        this.totalSaleAmount = totalSaleAmount;
        this.commissionFee = commissionFee;
        this.adFee = adFee;
        this.gradeDiscount = gradeDiscount;
        this.refundDeduction = refundDeduction;
        this.settlementAmount = settlementAmount;
        this.settlementStatus = settlementStatus;
        this.settlementDate = settlementDate;
        this.paidAt = paidAt;
        this.items = null; // Service에서 설정
        this.latestDisputeStatus = null; // Service에서 설정
        this.adjustmentAmount = adjustmentAmount;
        this.adjustmentMemo = adjustmentMemo;
        this.adjustedAt = adjustedAt;
    }
}