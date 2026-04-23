package com.goodee.b2b.settlement.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class DisputeRejectRequestDto {
    private Long disputeId;
    private Long settlementId;
    private String rejectReason;
}