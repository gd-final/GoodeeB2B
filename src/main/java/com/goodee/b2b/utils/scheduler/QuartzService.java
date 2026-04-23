package com.goodee.b2b.utils.scheduler;

import com.goodee.b2b.utils.exception.exs.ScheduleException;
import lombok.RequiredArgsConstructor;
import org.quartz.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;

@Service
@RequiredArgsConstructor
public class QuartzService {

    private final Scheduler scheduler;

    private final ScheduleManageRepository scheduleR;
    private final ScheduleRecordRepository recordR;

    @Transactional
    public void setOneTimeScheduler(SetOneTimeSchedulerDto dto){

        ScheduleManage manage = createNewOneTimeScheduler(dto);
        dto = createNewOneTimeRecord(manage, dto);


        JobDetail jobDetail = JobBuilder.newJob()
                .withIdentity(dto.getJobName(), dto.getJobGroup())
                .usingJobData("recordId", dto.getRecordId())
                .usingJobData("domainType", dto.getDomainType())
                .usingJobData("targetId", dto.getTargetId())
                .build();

        Trigger trigger = TriggerBuilder.newTrigger()
                .withIdentity(dto.getTriggerName(), dto.getJobGroup())
                .forJob(jobDetail)
                .startAt(Date.from(dto.getRunAt().atZone(ZoneId.of("Asia/Seoul")).toInstant()))
                .build();

        try{
            scheduler.scheduleJob(jobDetail, trigger);
        } catch (SchedulerException e) {
            throw new ScheduleException("Quartz 등록 중 오류 발생");
        }
    }

    public void setStaticCronScheduler(ScheduleManage schedule){
        JobKey jobKey = JobKey.jobKey(schedule.getJobName(), schedule.getJobGroup());
        TriggerKey triggerKey = TriggerKey.triggerKey(schedule.getTriggerName(), schedule.getJobGroup());

        try {
            JobDetail jobDetail = JobBuilder.newJob(QuartzJob.class)
                    .withIdentity(jobKey)
                    .usingJobData("manageId", schedule.getId())
                    .usingJobData("domainType", schedule.getDomainType())
                    .usingJobData("targetId", schedule.getTargetId())
                    .storeDurably()
                    .build();

            Trigger trigger = TriggerBuilder.newTrigger()
                    .withIdentity(triggerKey)
                    .forJob(jobDetail)
                    .withSchedule(
                            CronScheduleBuilder
                                    .cronSchedule(schedule.getCronExpression())
                                    .withMisfireHandlingInstructionFireAndProceed()
                    )
                    .build();

            if (scheduler.checkExists(jobKey)) {
                scheduler.deleteJob(jobKey);
            }

            scheduler.scheduleJob(jobDetail, trigger);

        } catch (SchedulerException e) {
            throw new ScheduleException("정적 cron Quartz 등록 중 오류 발생");
        }
    }

    public void setRetryScheduler(ScheduleRecord record){
        ScheduleManage manage = record.getSchedule();
        JobDetail jobDetail = JobBuilder.newJob()
                .withIdentity(manage.getJobName(), manage.getJobGroup())
                .usingJobData("recordId", record.getId())
                .usingJobData("domainType", manage.getDomainType())
                .usingJobData("targetId", manage.getTargetId())
                .build();

        Trigger trigger = TriggerBuilder.newTrigger()
                .withIdentity(manage.getTriggerName(), manage.getJobGroup())
                .forJob(jobDetail)
                .startAt(Instant.now())
                .build();

        try{
            scheduler.scheduleJob(jobDetail, trigger);
        } catch (SchedulerException e) {
            throw new ScheduleException("Quartz 등록 중 오류 발생");
        }
    }

    public ScheduleManage createNewOneTimeScheduler(SetOneTimeSchedulerDto dto){
        ScheduleManage manage = ScheduleManage.builder()
                .jobGroup(dto.getJobGroup())
                .jobName(dto.getJobName())
                .triggerName(dto.getTriggerName())
                .domainType(dto.getDomainType())
                .targetId(dto.getTargetId())
                .runAt(dto.getRunAt())
                .schedulerType("START_AT")
                .cronExpression(null)
                .scheduleActive(true)
                .maxRetryCount(5)
                .createdAt(LocalDateTime.now())
                .build();

        scheduleR.save(manage);
        return manage;
    }

    public SetOneTimeSchedulerDto createNewOneTimeRecord(ScheduleManage manage, SetOneTimeSchedulerDto dto){
        ScheduleRecord record = ScheduleRecord.builder()
                .schedule(manage)
                .scheduleStatus("READY")
                .retryCount(0)
                .lastFireAt(null)
                .nextRetryAt(null)
                .errorMessage(null)
                .build();

        recordR.save(record);

        dto.setRecordId(record.getId());
        return dto;
    }

    // 스케줄러 조정이 필요할 경우 보통 삭제 후 재등록 한다고 함
    public void reSchedule(SetOneTimeSchedulerDto dto){
        JobKey jobKey = JobKey.jobKey(dto.getJobName(), dto.getJobGroup());
        if(existsJob(jobKey)) deleteJob(jobKey);

        setOneTimeScheduler(dto);
    }

    public boolean existsJob(String jobGroup, String jobName){
        JobKey jobKey = JobKey.jobKey(jobName, jobGroup);
        try{
            return scheduler.checkExists(jobKey);
        } catch (SchedulerException e) {
            throw new ScheduleException("Quartz 등록 여부 확인 중 오류 발생");
        }
    }

    public boolean existsJob(JobKey jobKey){
        try{
            return scheduler.checkExists(jobKey);
        } catch (SchedulerException e) {
            throw new ScheduleException("Quartz 등록 여부 확인 중 오류 발생");
        }
    }

    public void deleteJob(String jobGroup, String jobName){
        JobKey jobKey = JobKey.jobKey(jobName, jobGroup);
        try {
            if(existsJob(jobKey)) scheduler.deleteJob(jobKey);
        } catch (SchedulerException e) {
            throw new ScheduleException("Quartz 삭제 중 오류 발생");
        }
    }

    public void deleteJob(JobKey jobKey){
        try {
            if(existsJob(jobKey)) scheduler.deleteJob(jobKey);
        } catch (SchedulerException e) {
            throw new ScheduleException("Quartz 삭제 중 오류 발생");
        }
    }


}
