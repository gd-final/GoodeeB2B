package com.goodee.b2b.product.dto;

import com.goodee.b2b.product.entity.ProductHistory;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GroupedHistoryDto {

    private String changedBy;
    private String reason;
    private LocalDateTime created;
    private List<ProductHistoryDto> items;

    public static GroupedHistoryDto from(List<ProductHistory> histories) {
        ProductHistory first = histories.get(0);
        return GroupedHistoryDto.builder()
                .changedBy(first.getChangedBy())
                .reason(first.getReason())
                .created(first.getCreated())
                .items(histories.stream()
                        .map(ProductHistoryDto::from)
                        .collect(Collectors.toList()))
                .build();
    }
}