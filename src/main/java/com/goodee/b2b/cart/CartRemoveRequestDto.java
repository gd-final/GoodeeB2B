package com.goodee.b2b.cart;


import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.List;

@Getter
@NoArgsConstructor
public class CartRemoveRequestDto {

    @NotNull(message = "삭제할 상품이 선택되지 않았습니다.")
    private List<Long> cartItemIds;

}
