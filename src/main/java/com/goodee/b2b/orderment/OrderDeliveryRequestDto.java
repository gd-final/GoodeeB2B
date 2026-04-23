package com.goodee.b2b.orderment;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class OrderDeliveryRequestDto {
    private Integer seq;
    private String receiverName;
    private String receiverPhone;
    private String receiverZip;
    private String receiverAddress;
    private String receiverDetailAddress;
    private String deliveryMemoType;
    private String deliveryMemo;
    private List<OrderDeliveryItemRequestDto> items;
}
