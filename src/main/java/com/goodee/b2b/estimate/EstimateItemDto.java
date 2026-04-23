package com.goodee.b2b.estimate;

import com.goodee.b2b.orderment.OrderSelectionRequestDto;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EstimateItemDto {

    private Long id;
    private Long estimateId;
    private Long productId;
    private Long productOptionId;
    private String productName;
    private String productDisplayName;

    private Integer quantity;
    private Integer productTotalPrice;
    private Integer optionAddPrice;
    private Integer optionTotalPrice;

    private String snapshotOption;
    private String snapshotOpValueIds;
    private String optionSummary;
}

