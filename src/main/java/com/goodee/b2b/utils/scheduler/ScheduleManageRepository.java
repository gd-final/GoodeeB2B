package com.goodee.b2b.utils.scheduler;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ScheduleManageRepository extends JpaRepository<ScheduleManage, Long> {

    Optional<ScheduleManage> findByJobGroupAndJobName(String jobGroup, String jobName);
}
