package com.goodee.b2b.cs;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class FaqDto {

    private Long faqId;
    private Long memberId;

    private String question;
    private String description;
    private FaqTagEnum tag; // ENUM → String으로 받는게 편함

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    private Boolean isDeleted;
}
