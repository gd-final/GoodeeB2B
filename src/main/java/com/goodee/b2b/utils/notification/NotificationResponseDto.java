package com.goodee.b2b.utils.notification;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificationResponseDto {


    private String recipientId;
    // 기입용
    private String type;
    private String title;
    private String content;
    private String scope;

    private String linkUrl;

    private boolean important;
    private LocalDateTime created;

    // user 개별 알림용
    private String targetEmail;

    // recipient
    private boolean read;

}
