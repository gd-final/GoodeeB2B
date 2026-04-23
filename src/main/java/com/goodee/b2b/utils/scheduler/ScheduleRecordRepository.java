package com.goodee.b2b.utils.scheduler;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface ScheduleRecordRepository extends JpaRepository<ScheduleRecord, Long> {

    @Query("""
        SELECT sr
        FROM ScheduleRecord sr
        JOIN FETCH sr.schedule sm
        WHERE sr.retryCount <= sm.maxRetryCount
        AND sm.scheduleActive = true
        AND sr.scheduleStatus = 'FAILED'
        AND sr.nextRetryAt <= :now
    """)
    List<ScheduleRecord> findAllByRetryTargets(@Param("now")LocalDateTime now);
}
