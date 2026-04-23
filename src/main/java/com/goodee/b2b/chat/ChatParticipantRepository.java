package com.goodee.b2b.chat;

import com.goodee.b2b.member.Member;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ChatParticipantRepository extends JpaRepository<ChatParticipant, Long>, ChatParticipantRepositoryForDsl {
    @Query("""
        SELECT cp
        FROM ChatParticipant cp
        JOIN cp.chat cr
        LEFT JOIN FETCH cp.lastReadMessage lrm
        WHERE cp.member.id = :memberId
        AND cr.id = :chatId
    """)
    Optional<ChatParticipant> findMyChat(@Param("memberId") Long memberId, @Param("chatId") Long chatId);

    @Query("""
        SELECT DISTINCT cp.member
        FROM ChatParticipant cp
        WHERE cp.chat.id = :chatId
    """)
    List<Member> findAllMemberByChatId(@Param("chatId") Long chatId);

    @Query("""
        SELECT CASE WHEN COUNT(cp) > 0 THEN true ELSE false END
        FROM ChatParticipant cp
        WHERE cp.chat.id = :chatId
          AND cp.member.id = :memberId
    """)
    boolean existsParticipant(@Param("chatId") Long chatId, @Param("memberId") Long memberId);
}
