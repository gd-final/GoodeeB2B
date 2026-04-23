package com.goodee.b2b.delivery.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class RefundTrackingRegisterDto {
    private Long refundId;
    private String trackingNumber;
    private String carrier;
}