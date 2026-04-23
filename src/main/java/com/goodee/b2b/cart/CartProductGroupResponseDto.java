package com.goodee.b2b.cart;

import com.goodee.b2b.product.dto.QuantityPriceTierDto;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CartProductGroupResponseDto {
    private Long productId;
    private String productName;
    private String categoryName;
    private String mainImg;

    private Integer price; // 수량기준 단가
    private Integer discountRate;
    private Integer finalPrice; // 수량기준 할인 단가
    private Integer moq;

    private Integer baseSubtotalPrice;   // 할인단가 * 수량
    private Integer subtotalPrice; // 소계
    private Integer totalPrice;    // VAT 포함 총 구매금액

    private Integer saleTotalPrice;


    private List<QuantityPriceTierDto> quantityPriceTiers;

    private Integer totalQuantity;
    private List<CartItemOptionRowDto> items;
}
