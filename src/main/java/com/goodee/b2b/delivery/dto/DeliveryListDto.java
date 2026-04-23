package com.goodee.b2b.delivery.dto;

import com.goodee.b2b.delivery.enums.DeliveryStatus;
import com.goodee.b2b.delivery.enums.DeliveryType;
import com.querydsl.core.annotations.QueryProjection;
import lombok.Getter;

import java.sql.Timestamp;
import java.time.LocalDateTime;

@Getter
public class DeliveryListDto {
    private Long deliveryId;
    private Long ordermentId;
    private Integer seq;
    private DeliveryType deliveryType;
    private String trackingNumber;
    private String carrier;
    private DeliveryStatus statusCode;
    private String receiverName;
    private String receiveAddress;
    private String deliveryMemo;
    private String productName;
    private String productDisplayName;
    private String buyerName;
    private String sellerName;
    private LocalDateTime confirmedAt;
    private LocalDateTime created;
    private String refundTrackingNumber;
    private String refundCarrier;
    private String refundStatus;

    @QueryProjection
    public DeliveryListDto(Long deliveryId, Long ordermentId, Integer seq,
                           DeliveryType deliveryType, String trackingNumber,
                           String carrier, DeliveryStatus statusCode,
                           String receiverName, String receiveAddress, String deliveryMemo,
                           String productName, String productDisplayName, String buyerName,
                           String sellerName,
                           Timestamp confirmedAt, Timestamp created,
                           String refundTrackingNumber, String refundCarrier, String refundStatus) {
        this.deliveryId          = deliveryId;
        this.ordermentId         = ordermentId;
        this.seq                 = seq;
        this.deliveryType        = deliveryType;
        this.trackingNumber      = trackingNumber;
        this.carrier             = carrier;
        this.statusCode          = statusCode;
        this.receiverName        = receiverName;
        this.receiveAddress      = receiveAddress;
        this.deliveryMemo        = deliveryMemo;
        this.productName         = productName;
        this.productDisplayName  = productDisplayName;
        this.buyerName           = buyerName;
        this.sellerName          = sellerName;
        this.confirmedAt         = confirmedAt != null ? confirmedAt.toLocalDateTime() : null;
        this.created             = created     != null ? created.toLocalDateTime()     : null;
        this.refundTrackingNumber = refundTrackingNumber;
        this.refundCarrier        = refundCarrier;
        this.refundStatus = refundStatus;
    }
}
