package com.goodee.b2b.cs;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
public class NoticeDto {

    private Long noticeId;
    private Long memberId;
    private NoticeTagEnum tag;
    private String title;
    private String content;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    private Boolean isDeleted;
    private Boolean isImportant;
    private List<Long> deleteFileIds;
}
