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
public class ChatReportItemResponseDto {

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

    // 주문 정보
    private Long orderId;
    // 참가자 정보
    private String buyerId;
    private String sellerId;
    private boolean assignedAdmin;

    // 상품 정보
    // 상품 이름
    private String productName;
    // 상품 이미지
    private String productImage;

    // 신고 정보
    // 신고자 Id(채팅 조회 등 사용), 해시
    private String reporterId;
    // 신고 유형
    private ReportType reportType; // Enum 타입으로 유지
    private String reportTypeDescription; // 화면에 뿌려줄 필드
    // 신고 내용
    private String reportContent;
    // 처리 여부
    private boolean resolved;
    // 신고자 역할(구매자, 판매자)
    private String reporterName;
    // 신고 대상자 역할(구매자, 판매자, 관리자)
    private String targetName;
    // 해시
    private String reportId;
    // 제 3 관리자 참가 여부
    private boolean assignedReport;
    // 신고 접수일
    private LocalDateTime reportedAt;

    // Getter에서 처리하는 방식 (추가 코드 없음)
    public String getReportTypeDescription() {
        return (this.reportType != null) ? this.reportType.getDescription() : "";
    }
}
