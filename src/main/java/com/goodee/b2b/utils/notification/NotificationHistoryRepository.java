package com.goodee.b2b.utils.notification;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface NotificationHistoryRepository extends JpaRepository<NotificationHistory, Long> {

    @Query("""
        SELECT nh
        FROM NotificationHistory nh
        WHERE nh.scope = 'BROADCAST'
        AND NOT EXISTS (
            SELECT nr
            FROM NotificationRecipient nr
            WHERE nr.notification = nh
            AND nr.receiver.id = :memberId
        )
    """)
    List<NotificationHistory> findNotRecipientByMemberId(@Param("memberId") Long memberId);
}
