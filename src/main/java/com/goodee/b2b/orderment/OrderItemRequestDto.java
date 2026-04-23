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
public class OrderItemRequestDto {
    private Long productId;
    private String productName;
    private String productImage;
    private Integer quantity;
    // 기본 단가
    private Integer baseUnitPrice;
    private Integer optionAddPrice;

    // 선택된 다중옵션 조합 목록
    private List<OrderSelectionRequestDto> selections;
    private Integer finalTotalPrice;
    private String optionSummary;


}
