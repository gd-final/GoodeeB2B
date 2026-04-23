package com.goodee.b2b.utils.scheduler;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SetOneTimeSchedulerDto {

    // 자동 기입되게 <- DB PK 삽입 자리
    private Long recordId;

    // 종류(대분류): order, delivery 등
    private String jobGroup;
    // 작업 고유 이름: cancel-order-123, 행위-종류-id 등
    private String jobName;
    // jobName, jobGroup 조합으로 jobKey 식별 -> 등록확인, 삭제 메서드 등 호출 시 식별자

    // 트리거 고유 이름: cancel-order-trigger-123, 행위-종류-trigger-id등
    private String TriggerName;
    // 실행 메서드 분기: SETTLE_PAYMENT(정산), APPROVAL_PRODUCT_REGISTER(상품 승인)
    private String domainType;
    // id
    private String targetId;
    // 실행 시점: LocalDateTime.now().plusDays(15); 등
    private LocalDateTime runAt;
}
