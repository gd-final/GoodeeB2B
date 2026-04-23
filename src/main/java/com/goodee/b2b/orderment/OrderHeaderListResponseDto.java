package com.goodee.b2b.orderment;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.sql.Timestamp;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderHeaderListResponseDto {
    // 암호화 orderId
    private String orderId;

    // 상품명
    private String productName;
    private String productDisplayName;
    private String nation;
    // 수량
    private Integer quantity;
    // 최종 가격
    private Integer finalTotalPrice;
    // 결제일시
    private Timestamp completedAt;

}
