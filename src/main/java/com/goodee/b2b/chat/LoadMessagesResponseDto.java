package com.goodee.b2b.chat;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LoadMessagesResponseDto {

    private List<MessageResponseDto> messagesOfChat;
    private Long lastReadMessageId;
}
