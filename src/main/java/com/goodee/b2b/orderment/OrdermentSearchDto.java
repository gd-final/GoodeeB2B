package com.goodee.b2b.orderment;


import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
public class OrdermentSearchDto {
    private OrderStatus status;
    private LocalDate createdFrom;
    private LocalDate createdTo;
    private String productName;
}
