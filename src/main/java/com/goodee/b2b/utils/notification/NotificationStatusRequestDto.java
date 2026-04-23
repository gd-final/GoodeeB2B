package com.goodee.b2b.utils.notification;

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
public class NotificationStatusRequestDto {

    // 단일
    private String recipientId;
    // 일괄
    private List<String> recipientIds;

    private boolean read;
    private LocalDateTime readAt;

    private boolean deleted;
    private LocalDateTime deletedAt;
}
