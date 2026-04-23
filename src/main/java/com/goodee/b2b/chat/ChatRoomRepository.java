package com.goodee.b2b.chat;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ChatRoomRepository extends JpaRepository<ChatRoom, Long> {

    @Query("""
        SELECT cr
        FROM ChatRoom cr
        WHERE cr.roomType = 'INQUIRY'
        AND cr.assignedAdmin = false
        AND cr.closed = false
        ORDER BY cr.createdAt ASC
    """)
    Slice<ChatRoom> findAllByUnsignedInquiry(Pageable pageable);

    @Query("""
        SELECT DISTINCT crt.chat
        FROM ChatReport crt
        WHERE crt.resolved = false
        AND crt.chat.assignedAdmin = false
        ORDER BY crt.createdAt ASC
    """)
    List<ChatRoom> findAllByUnsignedReport();

    @Override
    @EntityGraph(attributePaths = {"orderment"})
    Optional<ChatRoom> findById(Long chatId);

    Optional<ChatRoom> findByOrdermentOrderId(Long ordermentId);
}
