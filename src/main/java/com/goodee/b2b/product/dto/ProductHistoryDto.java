package com.goodee.b2b.product.dto;

import com.goodee.b2b.product.entity.ProductHistory;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductHistoryDto {

    private Long id;
    private String targetColumn;
    private String valueBefore;
    private String valueAfter;
    private String changedBy;
    private String reason;
    private LocalDateTime created;


    public static ProductHistoryDto from(ProductHistory history) {
        return ProductHistoryDto.builder()
                .id(history.getId())
                .targetColumn(history.getTargetColumn())
                .valueBefore(history.getValueBefore())
                .valueAfter(history.getValueAfter())
                .changedBy(history.getChangedBy())
                .reason(history.getReason())
                .created(history.getCreated())
                .build();
    }
}