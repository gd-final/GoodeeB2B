package com.goodee.b2b.delivery.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class TrackingRegisterDto {
    private Long deliveryId;
    private String trackingNumber;
    private String carrier;
}