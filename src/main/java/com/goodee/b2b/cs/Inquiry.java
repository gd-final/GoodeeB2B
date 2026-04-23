package com.goodee.b2b.cs;

import jakarta.persistence.*;
import lombok.*;


import java.time.LocalDateTime;

@Entity
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Table(name = "inquiry")
public class Inquiry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long inquiryId;

    // 제품 ID (nullable)
    @Column(name = "product_id")
    private Long productId;

    // 유저 ID
    @Column(name = "member_id", nullable = false)
    private Long memberId;

    // 문의 유형 ENUM
    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false)
    private InquiryTypeEnum type;

    // 제목
    @Column(name = "title", nullable = false, length = 255)
    private String title;

    // 내용
    @Column(name = "content", nullable = false, columnDefinition = "TEXT")
    private String content;

    // 이메일 알림 여부
    @Column(name = "email_notify", nullable = false)
    private Boolean emailNotify;

    // 이메일
    @Column(name = "email", nullable = false, length = 255)
    private String email;

    // 상태 ENUM
    @Enumerated(EnumType.STRING)
    @Column(name = "inquiry_status", nullable = false)
    private InquiryStatusEnum inquiryStatusEnum;

    // 생성일
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    // 첫 답변완료일
    @Column(name = "first_answered_at")
    private LocalDateTime firstAnswerAt;

    // 마감일
    @Column(name = "closed_at")
    private LocalDateTime closedAt;
}
