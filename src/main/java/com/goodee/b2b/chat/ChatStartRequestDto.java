package com.goodee.b2b.chat;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChatStartRequestDto {

    // 관리자
    private RoomType roomType;
    private InquiryType inquiryType;

    // 구매, 판매자
    private String orderId;

    private String message;
}
