package com.goodee.b2b.portOne;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PortOneRefundCancelRequest {
    private Integer amount;
    private Integer currentCancellableAmount;
    private String reason;
}
