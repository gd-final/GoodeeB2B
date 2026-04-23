package com.goodee.b2b.chat;

import com.goodee.b2b.member.SanctionLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChatReportResolveDto {
    private String chatId;
    private String reportId;
    private String sanctionName;
    private SanctionLevel sanctionLevel;
    private String reason;
}
