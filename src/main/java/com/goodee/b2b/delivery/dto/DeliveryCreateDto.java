package com.goodee.b2b.delivery.dto;

import com.goodee.b2b.delivery.enums.DeliveryType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.List;

@Getter
@NoArgsConstructor
@Builder
@AllArgsConstructor
public class DeliveryCreateDto {
    private Long ordermentId;
    private Integer seq;
    private DeliveryType deliveryType;
    private String receiverName;
    private String receiverZipcode;
    private String receiveAddress;
    private Long addressId;
    private String deliveryMemo;
    private String senderName;
    private String sendAddress;
    private List<DeliveryItemRequest> items; // estimateItemIds → items로 변경

    @Getter
    @NoArgsConstructor
    @Builder
    @AllArgsConstructor
    public static class DeliveryItemRequest {
        private Long estimateItemId;
        private Integer quantity; // 이 배송지로 가는 수량
    }
}