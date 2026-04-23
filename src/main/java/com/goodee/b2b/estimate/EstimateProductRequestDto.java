package com.goodee.b2b.estimate;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EstimateProductRequestDto {

    private Long productId;
    private String productName;

    private Integer unitPrice;
    private Integer salePercent;
    private Integer salePrice;
    private Integer finalPrice;

    private Integer totalQuantity;

    private Integer baseSubtotalPrice;
    private Integer supplyPrice;

    // 기존 프론트 호환용 금액. 신규 요청에서는 finalTotalPrice와 같은 값으로 보낸다.
    private Integer totalPrice;
    // 판매자 추가 할인까지 적용된 최종 결제금액.
    private Integer finalTotalPrice;

    private List<EstimateOptionRequestDto> options;
}
