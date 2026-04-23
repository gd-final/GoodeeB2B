package com.goodee.b2b.chat;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;

import java.util.List;

public interface ChatParticipantRepositoryForDsl {
    Slice<ChatParticipant> getMyAllChatInCondition(Long memberId, RoomType roomType, String roleType, Pageable pageable);
}
