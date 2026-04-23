package com.goodee.b2b.settlement.dto;

import com.goodee.b2b.settlement.enums.DisputeStatus;
import lombok.Getter;

import java.sql.Timestamp;
import java.time.LocalDateTime;

@Getter
public class SettlementItemDto {

    private Long settlementItemId;
    private Long ordermentId;
    private String productName;
    private String productDisplayName;
    private int totalSaleAmount;
    private LocalDateTime createdAt;
    private DisputeStatus disputeStatus;
    private Integer refundAmount;
    private boolean refunded;

    // Timestamp로 받아서 LocalDateTime으로 변환
    public SettlementItemDto(Long settlementItemId, Long ordermentId, String productName, String productDisplayName,
                             int totalSaleAmount, Timestamp completedAt,
                             Integer refundAmount) {
        this.settlementItemId = settlementItemId;
        this.ordermentId = ordermentId;
        this.productName = productName;
        this.productDisplayName = productDisplayName;
        this.totalSaleAmount = totalSaleAmount;
        this.createdAt = completedAt != null ? completedAt.toLocalDateTime() : null;
        this.refundAmount = refundAmount;
        this.refunded = refundAmount != null && refundAmount > 0;
        this.disputeStatus = null;
    }

    public void setDisputeStatus(DisputeStatus disputeStatus) {
        this.disputeStatus = disputeStatus;
    }
}