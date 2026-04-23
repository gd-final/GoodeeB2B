package com.goodee.b2b.utils.scheduler;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Component
@RequiredArgsConstructor
public class StaticScheduleBootstrapRunner implements ApplicationRunner {

    private final ScheduleManageRepository scheduleR;
    private final QuartzService quartzS;

    @Override
    @Transactional
    public void run(ApplicationArguments args) throws Exception {
        for(StaticScheduler item : StaticScheduler.values()){

            ScheduleManage schedule = scheduleR
                    .findByJobGroupAndJobName(item.getJobGroup(), item.getJobName())
                    .map(existing -> syncExisting(existing, item))
                    .orElseGet(() -> createSchedule(item));

            scheduleR.save(schedule);

            if(schedule.isScheduleActive()){
                quartzS.setStaticCronScheduler(schedule);
            }
            else{
                quartzS.deleteJob(schedule.getJobGroup(), schedule.getJobName());
            }
        }
        log.info("정적 cron bootstrap 완료");
    }

    private ScheduleManage createSchedule(StaticScheduler item){
        return ScheduleManage.builder()
                .jobGroup(item.getJobGroup())
                .jobName(item.getJobName())
                .triggerName(item.getTriggerName())
                .domainType(item.getDomainType())
                .targetId(item.getTargetId())
                .schedulerType("CRON")
                .cronExpression(item.getCronExpression())
                .scheduleActive(item.isActive())
                .maxRetryCount(item.getMaxRetryCount())
                .build();
    }

    private ScheduleManage syncExisting(ScheduleManage existing, StaticScheduler item){
        existing.setTriggerName(item.getTriggerName());
        existing.setDomainType(item.getDomainType());
        existing.setTargetId(item.getTargetId());
        existing.setSchedulerType("CRON");
        existing.setCronExpression(item.getCronExpression());
        existing.setScheduleActive(item.isActive());
        existing.setMaxRetryCount(item.getMaxRetryCount());

        return existing;
    }
}
