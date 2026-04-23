package com.goodee.b2b.orderment.payment;

import lombok.Getter;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

@Getter
@Setter
public class AdminRefundSearchDto {
    private String buyerName;
    private String sellerName;
    private String productName;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate startDate;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate endDate;

    // PENDING(환불 대기) / COMPLETED(환불 완료) -> 배송 반품 상태랑은 다른거
    private String refundState;

    private int page = 0;
    private int size = 10;
}