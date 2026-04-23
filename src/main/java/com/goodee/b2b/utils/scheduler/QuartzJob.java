package com.goodee.b2b.utils.scheduler;

import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.quartz.JobExecutionContext;
import org.quartz.JobExecutionException;
import org.springframework.scheduling.quartz.QuartzJobBean;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.Optional;

@Component
@RequiredArgsConstructor
@Slf4j
public class QuartzJob extends QuartzJobBean {

    private final QuartzRunningService runningService;

    private final ScheduleManageRepository scheduledR;
    private final ScheduleRecordRepository recordR;
    @Override
    protected void executeInternal(JobExecutionContext context) throws JobExecutionException {
        String domainType = context.getMergedJobDataMap().getString("domainType");
        String targetId = context.getMergedJobDataMap().getString("targetId");
        log.info("Quartz job 실행 domainType={}, targetId={}", domainType, targetId);

        // try-catch로 잡아서 catch에서 DB에 실패 기록하고 일정 시간마다 @Scheduler에서 실패 id 조회해서 ㄱㄱ
        // 메서드 쪽에서 throws로 던져줘야함
        ScheduleRecord record = null;
        try{
            // cron에만 manageId 담아, 재실행은 무조건 recordId담아서 중복 생성 방지
            if(context.getMergedJobDataMap().getString("manageId") != null){
                ScheduleManage manage = scheduledR.findByJobGroupAndJobName(context.getJobDetail().getKey().getGroup(),
                                context.getJobDetail().getKey().getName())
                        .orElseThrow(() -> new EntityNotFoundException("대상 스케줄이 DB에 존재하지 않습니다."));

                record = ScheduleRecord.builder()
                        .schedule(manage)
                        .scheduleStatus("PROCESS")
                        .retryCount(0)
                        .lastFireAt(LocalDateTime.now())
                        .nextRetryAt(null)
                        .errorMessage(null)
                        .build();
                recordR.save(record);
            }
            else {
                record = recordR.findById(context.getMergedJobDataMap().getLong("recordId"))
                        .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 record 조회 요청: " + context.getMergedJobDataMap().getLong("recordId")));
                record.setScheduleStatus("PROCESS");
                recordR.save(record);
            }
            runningService.process(domainType, targetId);

            record.setScheduleStatus("SUCCESS");
            record.setLastFireAt(LocalDateTime.now());
            recordR.save(record);
            if("START_AT".equals(record.getSchedule().getSchedulerType())){
                ScheduleManage manage = record.getSchedule();
                manage.setScheduleActive(false);
                scheduledR.save(manage);
            }
        } catch (Exception e) {
            // DB에 실패 기록 저장
            record.setErrorMessage(e.getMessage());
            record.setLastFireAt(LocalDateTime.now());
            record.setScheduleStatus("FAILED");
            record.setRetryCount(record.getRetryCount() + 1);
            // 재시도 횟수가 남았으면 5분 뒤에, 아니면 null
            if(record.getRetryCount() < record.getSchedule().getMaxRetryCount()) record.setNextRetryAt(LocalDateTime.now().plusMinutes(5));
            else record.setNextRetryAt(null);

        }
    }
}
