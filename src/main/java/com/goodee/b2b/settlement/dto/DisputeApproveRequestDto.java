package com.goodee.b2b.settlement.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class DisputeApproveRequestDto {
    private Long disputeId;
    private Long settlementId;
    private int adjustmentAmount;
    private String adjustmentMemo;
}