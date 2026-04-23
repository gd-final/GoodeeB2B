package com.goodee.b2b.cart;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CartItemOptionRowDto {
    private Long cartItemId;
    private Long productOptionId;
    private String optionLabel;
    private Integer optionAddPrice;
    private Integer quantity;

    private Integer rowSubtotalPrice; // 옵션 * 수량

}