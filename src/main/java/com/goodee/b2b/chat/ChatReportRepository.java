package com.goodee.b2b.chat;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ChatReportRepository extends JpaRepository<ChatReport, Long>, ChatReportRepositoryForDsl {
    boolean existsByChatIdAndReporterId(Long chatId, Long reporterId);

    boolean existsByTargetIdAndId(Long targetId, Long id);
}
