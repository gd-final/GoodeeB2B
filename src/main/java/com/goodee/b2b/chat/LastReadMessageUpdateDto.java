package com.goodee.b2b.chat;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LastReadMessageUpdateDto {

    // MessageId
    private Long messageId;

    // 암호화 ChatId
    private String chatId;
}
