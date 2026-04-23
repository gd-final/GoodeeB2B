package com.goodee.b2b.utils.scheduler;

import com.goodee.b2b.member.batch.GradeBatchService;
import com.goodee.b2b.orderment.OrdermentService;
import com.goodee.b2b.product.service.ProductService;
import com.goodee.b2b.settlement.service.SettlementService;
import com.goodee.b2b.utils.exception.exs.ScheduleException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class QuartzRunningService {

    private final GradeBatchService gradeBatchService;
    private final OrdermentService ordermentService;
    private final SettlementService settlementService;


    public void process(String domainType, String targetId) throws Exception {
        // 예외 발생 시 메서드 쪽에서 throws로 던져줘야함
        switch (domainType){
            case "SETTLE_PAYMENT":

                break;

            case "GRADE_UPDATE":
                gradeBatchService.processGradeUpdate();
                break;

            case "APPROVAL_PRODUCT_REGISTER":

                break;

            case "ORDER_DELIVERY_STATUS_SYNC":
                ordermentService.changeOrderStatus();
                break;

            case "SETTLE_PROCESSING":
                settlementService.processPendingSettlements();
                break;

            case "SETTLE_COMPLETE":
                settlementService.completeProcessingSettlements();
                break;

            default: throw new ScheduleException("지원하지 않는 domainType");
        }
    }
}
