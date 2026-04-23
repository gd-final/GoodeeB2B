package com.goodee.b2b.estimate;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
public class EstimateSearchDto {
    private EstimateStatus status;
    private LocalDate createdFrom;
    private LocalDate createdTo;
    private String productName;
}
