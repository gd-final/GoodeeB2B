package com.goodee.b2b.cart;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class CartItemUpdateRequestDto {

    @Min(value = 1, message = "수량은 1 이상이어야 합니다.")
    @Max(value = 30000, message = "비정상적인 수량 값입니다.")
    @NotNull(message = "수량은 필수입니다.")
    private Integer quantity;

    @NotNull(message = "수정할 장바구니 아이템이 선택되지 않았습니다.")
    private Long cartItemId;
}
