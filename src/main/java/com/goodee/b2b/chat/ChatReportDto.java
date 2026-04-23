package com.goodee.b2b.chat;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChatReportDto {

    // 암호화 chatId
    private String chatId;

    // 신고 유형
    private ReportType reportType;

    // 신고 내용
    private String content;

}
