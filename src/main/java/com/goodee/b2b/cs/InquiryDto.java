package com.goodee.b2b.cs;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InquiryDto {

    private Long inquiryId;
    private Long productId;
    private Long memberId;
    private String writerName;
    private String type;
    private String typeLabel;
    private String title;
    private String content;
    private Boolean emailNotify;
    private String email;
    private String inquiryStatus;
    private String inquiryStatusLabel;
    private LocalDateTime createdAt;
    private LocalDateTime firstAnswerAt;
    private LocalDateTime closedAt;
    private LocalDateTime autoCloseAt;
    private Boolean canEdit;
    private Boolean canComment;
    private Boolean showResolutionPrompt;
    private List<Long> deleteFileIds;
}
