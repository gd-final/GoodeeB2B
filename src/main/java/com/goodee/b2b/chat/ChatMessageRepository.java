package com.goodee.b2b.chat;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {

    @Query("""
        SELECT cm
        FROM ChatMessage cm
        WHERE cm.id IN (
            SELECT MAX(m.id)
            FROM ChatMessage m
            WHERE m.chat.id IN :chatIds
            GROUP BY m.chat.id
        )
    """)
    List<ChatMessage> findLastMessagesInChats(@Param("chatIds") List<Long> chatIds);

    @Query("""
        SELECT cm
        FROM ChatMessage cm
        JOIN FETCH cm.chat cr
        LEFT JOIN FETCH cr.orderment o
        WHERE cm.id = (
            SELECT MAX(m.id)
            FROM ChatMessage m
            WHERE m.chat.id = :chatId
            GROUP BY m.chat.id    
        )
    """)
    Optional<ChatMessage> findLastMessageInChat(@Param("chatId") Long chatId);

    // 채팅방 리스트 더블클릭 시 메세지 가져오는 쿼리
    // sender를 꺼내는 이유: mapping할 때 memberId 등 비교
    @Query("""
        SELECT cm
        FROM ChatMessage cm
        JOIN FETCH cm.sender sn
        WHERE cm.chat.id = :chatId
        AND cm.id < :messageId
        ORDER BY cm.id DESC
    """)
    List<ChatMessage> getBeforeMessages(@Param("chatId") Long chatId, @Param("messageId") Long messageId,
                                        Pageable pageable);

    @Query("""
        SELECT cm
        FROM ChatMessage cm
        JOIN FETCH cm.sender sn
        WHERE cm.chat.id = :chatId
        AND cm.id > :messageId
        ORDER BY cm.id ASC
    """)
    List<ChatMessage> getAfterMessages(@Param("chatId") Long chatId, @Param("messageId") Long messageId,
                                        Pageable pageable);

    @Query("""
        SELECT cm
        FROM ChatMessage cm
        JOIN FETCH cm.sender sn
        WHERE cm.chat.id = :chatId
        ORDER BY cm.id DESC
    """)
    List<ChatMessage> getLastMessages(@Param("chatId") Long chatId, Pageable pageable);

    // 채팅방 열려있으면 가져오는 단일 메세지 쿼리
    @EntityGraph(attributePaths = {"sender"})
    Optional<ChatMessage> findTopByChat_IdOrderByIdDesc(Long chatId);
}
