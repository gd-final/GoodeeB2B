package com.goodee.b2b.settlement.dto;

import com.goodee.b2b.settlement.enums.DisputeStatus;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@AllArgsConstructor
public class SettlementDisputeDto {
    private Long disputeId;
    private Long ordermentId;
    private String productName;
    private String productDisplayName;
    private String disputeReason;
    private DisputeStatus disputeStatus;
    private LocalDateTime createdAt;
    private String adminMemo;
    private LocalDateTime resolvedAt;
}