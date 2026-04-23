package com.goodee.b2b.utils.scheduler;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

@Entity
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EntityListeners(AuditingEntityListener.class)
public class ScheduleManage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // 스케줄링 기본 정보
    private String jobGroup;
    private String jobName;
    private String triggerName;
    private String domainType;
    private String targetId;
    private LocalDateTime runAt;

    // 스케줄러 기본 정보
    private String schedulerType;
    private String cronExpression;
    private boolean scheduleActive;

    private int maxRetryCount;

    @CreatedDate
    @Column(updatable = false)
    private LocalDateTime createdAt;

}
