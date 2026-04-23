package com.goodee.b2b.utils.notification;

import com.goodee.b2b.member.Member;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.security.core.parameters.P;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface NotificationRecipientRepository extends JpaRepository<NotificationRecipient, Long> {

    @Query("""
        SELECT nr 
        FROM NotificationRecipient nr 
        JOIN FETCH nr.notification n
        WHERE nr.receiver.id = :receiverId
        AND nr.deleted = false
        ORDER BY n.created DESC
                        """)
    Slice<NotificationRecipient> findAllByReceiverId(@Param("receiverId") Long receiverId, Pageable pageable);

    @Query("""
        SELECT nr
        FROM NotificationRecipient nr
        WHERE nr.id IN :ids
    """)
    List<NotificationRecipient> findAllByIds(@Param("ids") List<Long> ids);

    @Modifying(clearAutomatically = true)
    @Query("""
        UPDATE NotificationRecipient nr 
        SET nr.hasRead = true, 
        nr.readAt = CURRENT_TIMESTAMP 
        WHERE nr.receiver.id = :memberId
        AND nr.deleted = false
        AND nr.hasRead = false
    """)
    void allReadNotification(@Param("memberId") Long memberId);

    @Modifying(clearAutomatically = true)
    @Query("""
        UPDATE NotificationRecipient nr 
        SET nr.deleted = true, 
        nr.deletedAt = CURRENT_TIMESTAMP 
        WHERE nr.receiver.id = :memberId
        AND nr.deleted = false
    """)
    void allClearNotification(@Param("memberId") Long memberId);

    int countByReceiver_IdAndHasReadFalseAndDeletedFalse(Long receiverId);
}
