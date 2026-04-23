package com.goodee.b2b.utils.scheduler;

import com.goodee.b2b.banner.BannerService;
import com.goodee.b2b.cs.InquiryService;
import com.goodee.b2b.delivery.service.DeliveryService;
import com.goodee.b2b.estimate.EstimateService;
import com.goodee.b2b.member.MemberSanctionService;
import com.goodee.b2b.orderment.OrdermentService;
import com.goodee.b2b.product.service.ProductService;
import com.goodee.b2b.product.service.HomeProductService;
import com.goodee.b2b.search.SearchLogService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Component
@RequiredArgsConstructor
// SchedulerConfig 클래스를 생성해서 스레드풀 개수 조절을 망설이는 이유: 정합성
// -> 같은 DB를 건드리는 애들끼리 묶을까 아니면 시간을 다르게 주고 스레드풀을 1개로 가져갈까
public class ServiceScheduler {

    private final ScheduleRecordRepository recordR;
    private final QuartzService quartzS;
    private final SearchLogService searchLogService;
    private final OrdermentService ordermentService;
    private final MemberSanctionService memberSanctionS;
    private final HomeProductService homeProductService;
    private final BannerService bannerService;

    private final InquiryService inquiryService;
    private final EstimateService estimateService;
    private final ProductService productService;
    private final DeliveryService deliveryService;

    // 영업시간 앞, 뒤로 여유 조금 주고 5분, 35분 마다
    @Scheduled(cron = "0 5,35 7-20 * * *")
    public void checkReplyInquiry(){
        // 1:1 문의 답변 안된 문의 알림
            inquiryService.notifyUnansweredInquiry();
    }
    // 7시, 13시, 19시마다
    @Scheduled(cron = "0 0 7,13,19 * * *")
    public void checkEstimateConfirm(){
        // 견적서 요청 미응답 시 상태 변경
            estimateService.changeExpiredRequestedEstimate();
    }
    // 8시, 14시, 20시 3분에
    @Scheduled(cron = "0 3 8,14,20 * * *")
    public void checkBuyerPayment(){
        // 판매자가 견적서 승인 후 구매자 미결제 시 상태 변경
        estimateService.changeUnpaidOrderStatus();
    }

    // 8시, 16시, 21시 6분에
    @Scheduled(cron = "0 6 8,15,21 * * *")
    public void checkConfirmPurchase(){
        // 상품 수령 후 3일 간 구매확정 미처리 시 처리

    }

    // 영업시간 앞, 뒤로 여유 주고 9분에, 판매자도 퇴근이라는 걸 할테니까
    @Scheduled(cron = "0 9 7-20 * * *")
    public void checkStartDelivery(){
        // 주문일로부터 7일 이내 운송장 번호 미등록 시 상태 변경

    }

    // 하루 한 번 정지 제재 정지 계정 확인해서 풀어주기
    @Scheduled(cron = "30 0 0 * * *")
    public void turnActiveStatus(){
        memberSanctionS.releaseSuspendStatus();
    }

    // 매일 00시 10분에, 하루치 검색 로그를 Redis에서 RDB로 옮기기
    @Scheduled(cron = "0 10 0 * * *")
    public void insertRedisSearchData() {
        searchLogService.flushDailySearchLogs(LocalDate.now().minusDays(1));
    }

    // 매주 월요일 00시 5분에, 주간 인기 검색어 갱신하기
    @Scheduled(cron = "0 30 0 ? * MON")
    public void refreshWeeklyPopularKeywordsOnMonday() {
        searchLogService.refreshWeeklyPopularKeywords();
    }

    // 메서드 5분마다
    @Scheduled(fixedDelay = 300000)
    public void snapshotRealtimeSearchRanks() {
        // 실시간 인기 검색어 랭크 기준점 스냅샷 갱신하기
        searchLogService.snapshotCurrentRanks();
    }

//    // 임시로 10초마다 원래는 매일00시35분
//    @Scheduled(cron = "*/10 * * * * *")
////    @Scheduled(cron = "0 30 0 * * *")
//    public void refreshHomeProductCaches() {
//        // 메인페이지 상품 캐러셀들 Redis에 저장
//        homeProductService.refreshHomeProductCache(PageRequest.of(0, 20));
//        homeProductService.refreshCategoryHomeProductCaches(PageRequest.of(0, 20));
//        homeProductService.refreshHomeBestProductCache(PageRequest.of(0, 20));
//        homeProductService.refreshHomeMonthlyPopularProductCache(PageRequest.of(0, 20));
//    }

    // 매일 00시 20분에 실행
    @Scheduled(cron = "0 20 0 * * *")
    public void updateBannerStates() {
        // 노출중/만료 -> 대기/노출중 -> Redis갱신
        bannerService.expireActiveBanners();
        bannerService.activatePendingBanners();
        bannerService.refreshActiveBannerCache();
    }


    // 모든 배송지가 공통 상태가 되면 주문서 상태를 자동 동기화
    @Scheduled(cron = "0 32 * * * ?")
    public void orderDeliveryStatusSync() {
        ordermentService.changeOrderStatus();
    }

    // 매일 오전 10시, 3일 이상 승인 대기 중인 상품을 관리자에게 요약 알림
    @Scheduled(cron = "0 0 10 * * *")
    public void notifyStalePendingProducts() {
        productService.notifyStalePendingApprovals();
    }

    // 30분마다, 우체국 배송 추적 상태 동기화 (배달완료 시 구매자 알림)
    @Scheduled(cron = "0 0/30 * * * *")
    public void syncPostDeliveryTrackings() {
        deliveryService.syncAllInProgressTrackings();
    }


    // Quartz 실패 재실행
    @Scheduled(cron = "0 0/5 * * * *")
    public void retryFaildScheduleTasks(){

        List<ScheduleRecord> targets = recordR.findAllByRetryTargets(LocalDateTime.now());
        for(ScheduleRecord target : targets){
            quartzS.setRetryScheduler(target);
        }
    }
}
