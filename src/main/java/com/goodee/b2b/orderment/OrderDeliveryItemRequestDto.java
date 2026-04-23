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
public class OrderDeliveryItemRequestDto {
    private Long estimateItemId;
    private List<Long> optionValueIds;
    private Integer quantity;
}
