package com.goodee.b2b.delivery.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class DeliveryMapDto {
    private String trackingNumber;
    private String currentLocationText;
    private String statusText;
    private String receiverAddress;
}