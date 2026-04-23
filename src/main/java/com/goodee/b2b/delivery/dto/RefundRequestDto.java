package com.goodee.b2b.delivery.dto;

import com.goodee.b2b.delivery.enums.DeliveryType;
import lombok.Data;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Data
public class RefundRequestDto {
    private Long deliveryId;
    private Long deliveryItemId;
    private DeliveryType deliveryType;
    private String reason;
    private Integer refundQuantity;
}