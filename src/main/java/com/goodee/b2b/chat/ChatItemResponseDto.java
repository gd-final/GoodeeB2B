package com.goodee.b2b.chat;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChatItemResponseDto {

    // 채팅방 정보
    // 채팅방 해시 ID
    private String encryptChatId;
    // 채팅방 평문 ID(구독할 때 필요하더라)
    private Long chatId;
    // 채팅방 타입(구매-판매, 사용자-관리자)
    private String chatType;
    // 문의 유형(사용자-관리자)
    private String inquiryType;
    // 마지막 읽은 메세지 Id
    private Long lastReadMessageId;
    // 마지막 메세지 Id
    private Long lastMessageId;
    // 마지막 메세지(나 포함)
    private String lastMessage;
    // 마지막 메세지 시간
    private LocalDateTime lastMessageTime;
    // 채팅 종료 여부
    private boolean closed;
    // 상대방 이름: 구매자, 판매자, 관리자
    private String partnerName;

    // 주문 정보
    private Long orderId;

    // 상품 정보
    // 상품 이름
    private String productName;
    // 상품 이미지
    private String productImage;


}
