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
public class EstimateOptionRequestDto {

    private Long productOptionId;       // productOptionId

    // 예: ["Red", "S"]
    private List<String> optionSnapshot;         // 백엔드 == 프론트 인증용

    private Integer optionAddPrice;     // option_add_price         백엔드 == 프론트 인증용
    private Integer quantity;           // 옵션수량
    private Integer optionTotalPrice;   //   rowSubtotalPrice        백엔드 == 프론트 인증용
}
