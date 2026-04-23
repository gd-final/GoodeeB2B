package com.goodee.b2b.settlement.dto;

import com.goodee.b2b.settlement.enums.DisputeStatus;
import com.goodee.b2b.settlement.enums.SettlementStatus;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
public class AdminSettlementSubDto {

    private Long settlementId;
    private Long sellerId;
    private String sellerName;
    private boolean isParent;
    private int totalSaleAmount;
    private int commissionFee;
    private int adFee;
    private int gradeDiscount;
    private int refundDeduction;
    private int adjustmentAmount;
    private int settlementAmount;
    private SettlementStatus settlementStatus;
    private DisputeStatus latestDisputeStatus;
    private LocalDateTime paidAt;
    private boolean adjusted;

    public AdminSettlementSubDto(Long settlementId, Long sellerId, String sellerName,
                                 Integer isParentInt, int totalSaleAmount,
                                 int commissionFee, int adFee, int gradeDiscount,
                                 int refundDeduction, int adjustmentAmount,
                                 int settlementAmount,
                                 SettlementStatus settlementStatus,
                                 DisputeStatus latestDisputeStatus,
                                 LocalDateTime paidAt) {
        this.settlementId = settlementId;
        this.sellerId = sellerId;
        this.sellerName = sellerName;
        this.isParent = isParentInt != null && isParentInt == 1;
        this.totalSaleAmount = totalSaleAmount;
        this.commissionFee = commissionFee;
        this.adFee = adFee;
        this.gradeDiscount = gradeDiscount;
        this.refundDeduction = refundDeduction;
        this.adjustmentAmount = adjustmentAmount;
        this.settlementAmount = settlementAmount;
        this.settlementStatus = settlementStatus;
        this.latestDisputeStatus = latestDisputeStatus;
        this.paidAt = paidAt;
        this.adjusted = adjustmentAmount != 0;
    }

    public void setLatestDisputeStatus(DisputeStatus disputeStatus) {
        this.latestDisputeStatus = disputeStatus;
    }
}