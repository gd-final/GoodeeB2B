package com.goodee.b2b.settlement.service;

import com.goodee.b2b.delivery.entity.Delivery;
import com.goodee.b2b.member.Member;
import com.goodee.b2b.member.MemberAccountRepository;
import com.goodee.b2b.member.MemberRepository;
import com.goodee.b2b.orderment.Orderment;
import com.goodee.b2b.orderment.OrdermentRepository;
import com.goodee.b2b.product.repository.ProductRepository;
import com.goodee.b2b.settlement.dto.*;
import com.goodee.b2b.settlement.entity.Settlement;
import com.goodee.b2b.settlement.entity.SettlementDispute;
import com.goodee.b2b.settlement.entity.SettlementItem;
import com.goodee.b2b.settlement.enums.DisputeStatus;
import com.goodee.b2b.settlement.enums.SettlementStatus;
import com.goodee.b2b.settlement.repository.SettlementDisputeRepository;
import com.goodee.b2b.settlement.repository.SettlementHierarchyRepository;
import com.goodee.b2b.settlement.repository.SettlementItemRepository;
import com.goodee.b2b.settlement.repository.SettlementRepository;
import com.goodee.b2b.utils.exception.exs.AccessDeniedException;
import com.goodee.b2b.utils.notification.NotificationResponseDto;
import com.goodee.b2b.utils.notification.NotificationService;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class SettlementService {

    private final SettlementRepository settlementRepository;
    private final MemberRepository memberRepository;
    private final OrdermentRepository ordermentRepository;
    private final ProductRepository productRepository;
    private final SettlementItemRepository settlementItemRepository;
    private final MemberAccountRepository memberAccountRepository;
    private final SettlementDisputeRepository disputeRepository;
    private final SettlementPermissionService permissionService;
    private final SettlementHierarchyRepository hierarchyRepository;
    private final NotificationService notificationService;


    // 자식용
    public Page<SettlementListDto> getSettlements(SettlementSearchDto searchDto, Long memberId) {
        List<Long> sellerIds = resolveSellerIds(memberId);
        Pageable pageable = PageRequest.of(searchDto.getPage(), searchDto.getSize());
        return settlementRepository.searchSettlements(searchDto, sellerIds, pageable);
    }

    public SettlementDetailDto getSettlementDetail(Long settlementId, Long memberId) {
        List<Long> sellerIds = resolveSellerIds(memberId);
        SettlementDetailDto detail = settlementRepository.findSettlementDetail(settlementId);

        if (detail == null) throw new EntityNotFoundException("정산 내역을 찾을 수 없습니다.");
        if (!sellerIds.contains(detail.getSellerId())) throw new AccessDeniedException("접근 권한이 없습니다.");

        Member seller = memberRepository.findById(detail.getSellerId())
                .orElseThrow(() -> new EntityNotFoundException("회원을 찾을 수 없습니다."));
        Member owner = seller.getParentsEmail() == null ? seller
                : memberRepository.findByEmail(seller.getParentsEmail()).orElse(seller);
        memberAccountRepository.findByOwnerAndDeletedFalse(owner)
                .ifPresent(acc -> {
                    detail.setBankName(acc.getBankName());
                    detail.setAccountNumber(acc.getAccountNumber());
                });

        disputeRepository.findBySettlementIdOrderByCreatedAtDesc(settlementId)
                .stream().findFirst()
                .ifPresent(d -> detail.setLatestDisputeStatus(d.getDisputeStatus()));

        return detail;
    }

    public Page<SettlementItemDto> getSettlementItems(Long settlementId, Long memberId,
                                                      String productName,
                                                      LocalDateTime confirmedFrom,
                                                      LocalDateTime confirmedTo,
                                                      Boolean refunded,
                                                      int page, int size) {
        List<Long> sellerIds = resolveSellerIds(memberId);
        SettlementDetailDto detail = settlementRepository.findSettlementDetail(settlementId);

        if (detail == null) throw new EntityNotFoundException("정산 내역을 찾을 수 없습니다.");
        if (!sellerIds.contains(detail.getSellerId())) throw new AccessDeniedException("접근 권한이 없습니다.");

        Pageable pageable = PageRequest.of(page, size);
        Page<SettlementItemDto> items = settlementRepository.searchSettlementItems(
                settlementId, productName, confirmedFrom, confirmedTo, refunded, pageable);

        List<SettlementDispute> disputes = disputeRepository.findBySettlementIdOrderByCreatedAtDesc(settlementId);
        Map<Long, DisputeStatus> disputeMap = disputes.stream()
                .collect(Collectors.toMap(
                        SettlementDispute::getOrdermentId,
                        SettlementDispute::getDisputeStatus,
                        (a, b) -> a
                ));
        items.forEach(item -> item.setDisputeStatus(disputeMap.get(item.getOrdermentId())));

        return items;
    }

    public Map<String, Long> getStatusCounts(Long memberId) {
        List<Long> sellerIds = resolveSellerIds(memberId);
        return settlementRepository.countByStatus(sellerIds);
    }

    // 부모용
    public Page<AdminSettlementListDto> getSettlementsForParent(SettlementSearchDto searchDto, Long parentSellerId) {
        Pageable pageable = PageRequest.of(searchDto.getPage(), searchDto.getSize());
        return hierarchyRepository.findSettlementsForParent(searchDto, parentSellerId, pageable);
    }

    public AdminSettlementDetailDto getParentSettlementDetail(Long parentSellerId, String yearMonth) {
        AdminSettlementDetailDto detail = hierarchyRepository.findSettlementDetailForParent(parentSellerId, yearMonth);
        if (detail == null) throw new EntityNotFoundException("정산 내역을 찾을 수 없습니다.");
        return enrichSettlementDetail(detail, parentSellerId);
    }

    public Map<String, Long> getStatusCountsForParent(Long parentSellerId) {
        return hierarchyRepository.countByStatusForParent(parentSellerId);
    }


    // 관리자
    public Page<AdminSettlementListDto> getSettlementsForAdmin(SettlementSearchDto searchDto) {
        Pageable pageable = PageRequest.of(searchDto.getPage(), searchDto.getSize());
        return hierarchyRepository.findSettlementsForAdmin(searchDto, pageable);
    }

    public AdminSettlementDetailDto getAdminSettlementDetail(Long parentSellerId, String yearMonth) {
        AdminSettlementDetailDto detail = hierarchyRepository.findSettlementDetailForParent(parentSellerId, yearMonth);
        if (detail == null) throw new EntityNotFoundException("정산 내역을 찾을 수 없습니다.");
        return enrichSettlementDetail(detail, parentSellerId);
    }

    /**
     * 🚀 최적화된 부모+자식 통합 주문 내역 조회
     * N+1 쿼리 → 단일 DB 쿼리 + DB 레벨 페이징으로 성능 개선
     */
    public Page<SettlementItemDto> getAdminSettlementItems(Long parentSellerId, String yearMonth,
                                                           Long sellerId, String productName,
                                                           LocalDateTime confirmedFrom,
                                                           LocalDateTime confirmedTo,
                                                           Boolean refunded,
                                                           int page, int size) {
        Pageable pageable = PageRequest.of(page, size);

        // 🎯 최적화: HierarchyRepository의 단일 쿼리 사용
        return hierarchyRepository.findSettlementItemsForParent(
                parentSellerId, yearMonth, sellerId, productName,
                confirmedFrom, confirmedTo, refunded, pageable);
    }

    public Map<String, Long> getStatusCountsForAdmin() {
        return hierarchyRepository.countByStatusForAdmin();
    }

    // 정산 생성
    @Transactional
    public void createOrUpdateSettlementItem(Delivery delivery) {
        Orderment orderment = ordermentRepository.findById(delivery.getOrdermentId())
                .orElseThrow(() -> new EntityNotFoundException("주문 정보를 찾을 수 없습니다."));
        createOrUpdateSettlementItem(delivery, orderment.getFinalTotalPrice());
    }

    @Transactional
    public void createOrUpdateSettlementItem(Delivery delivery, int saleAmount) {
        Orderment orderment = ordermentRepository.findById(delivery.getOrdermentId())
                .orElseThrow(() -> new EntityNotFoundException("주문 정보를 찾을 수 없습니다."));

        log.info("createOrUpdateSettlementItem - ordermentId: {}, saleAmount: {}, sellerId: {}",
                orderment.getOrderId(), saleAmount, orderment.getSellerId());

        Member seller = memberRepository.findByIdWithSellerGrade(orderment.getSellerId())
                .orElseThrow(() -> new EntityNotFoundException("판매자 정보를 찾을 수 없습니다."));

        if (seller.getSellerGrade() == null && seller.getParentsEmail() != null) {
            seller = memberRepository.findByEmail(seller.getParentsEmail()).orElse(seller);
        }
        int benefit = seller.getSellerGrade() != null ? seller.getSellerGrade().getBenefit() : 0;

        var product = productRepository.findById(orderment.getProductId())
                .orElseThrow(() -> new EntityNotFoundException("상품 정보를 찾을 수 없습니다."));

        // SettlementCalculator 사용으로 변경
        int itemAdFee = SettlementCalculator.calculateAdFee(
                product.getLevel(),
                Boolean.TRUE.equals(product.getIsAd())
        );

        YearMonth thisMonth = YearMonth.now();
        LocalDateTime start = thisMonth.atDay(1).atStartOfDay();
        LocalDateTime end = thisMonth.atEndOfMonth().atTime(23, 59, 59);

        Settlement settlement = settlementRepository
                .findBySellerIdAndSettlementDateBetween(orderment.getSellerId(), start, end)
                .orElseGet(() -> {
                    Settlement newSettlement = Settlement.builder()
                            .seller(memberRepository.getReferenceById(orderment.getSellerId()))
                            .settlementStatus(SettlementStatus.PENDING)
                            .totalSaleAmount(0)
                            .commissionFee(0)
                            .adFee(0)
                            .gradeDiscount(0)
                            .refundDeduction(0)
                            .settlementDate(thisMonth.atEndOfMonth().atStartOfDay())
                            .build();
                    return settlementRepository.save(newSettlement);
                });

        SettlementItem item = SettlementItem.builder()
                .settlement(settlement)
                .orderment(ordermentRepository.getReferenceById(orderment.getOrderId()))
                .product(productRepository.getReferenceById(orderment.getProductId()))
                .totalSaleAmount(saleAmount)
                .build();
        settlementItemRepository.save(item);

        int newTotalSaleAmount = settlement.getTotalSaleAmount() + saleAmount;
        int newCommissionFee   = SettlementCalculator.calculateCommissionFee(newTotalSaleAmount);
        int newGradeDiscount   = SettlementCalculator.calculateGradeDiscount(newTotalSaleAmount, benefit);
        int newAdFee           = settlement.getAdFee() + itemAdFee;

        settlement.setTotalSaleAmount(newTotalSaleAmount);
        settlement.setCommissionFee(newCommissionFee);
        settlement.setGradeDiscount(newGradeDiscount);
        settlement.setAdFee(newAdFee);
        settlementRepository.save(settlement);
    }

    @Transactional
    public void applyRefundDeduction(Delivery delivery, int refundAmount) {
        Orderment orderment = ordermentRepository.findById(delivery.getOrdermentId())
                .orElseThrow(() -> new EntityNotFoundException("주문 정보를 찾을 수 없습니다."));

        YearMonth thisMonth = YearMonth.now();
        LocalDateTime start = thisMonth.atDay(1).atStartOfDay();
        LocalDateTime end = thisMonth.atEndOfMonth().atTime(23, 59, 59);

        Settlement settlement = settlementRepository
                .findBySellerIdAndSettlementDateBetween(orderment.getSellerId(), start, end)
                .orElseThrow(() -> new EntityNotFoundException("정산 내역을 찾을 수 없습니다."));

        settlement.setRefundDeduction(settlement.getRefundDeduction() + refundAmount);
        settlementRepository.save(settlement);

        log.info("환불 차감 적용 - settlementId: {}, refundAmount: {}", settlement.getId(), refundAmount);
    }

    /**
     * 매월 1일 00:00 - 지난 달 PENDING 정산을 PROCESSING으로 전환
     * QuartzRunningService에서 호출
     */
    @Transactional
    public void processPendingSettlements() {
        YearMonth lastMonth = YearMonth.now().minusMonths(1);
        LocalDateTime start = lastMonth.atDay(1).atStartOfDay();
        LocalDateTime end = lastMonth.atEndOfMonth().atTime(23, 59, 59);

        List<Settlement> targets = settlementRepository
                .findBySettlementStatusInAndSettlementDateBetween(
                        List.of(SettlementStatus.PENDING), start, end);

        log.info("정산 처리중 전환 시작 - 대상: {}건 ({}월)", targets.size(), lastMonth);

        for (Settlement s : targets) {
            s.setSettlementStatus(SettlementStatus.PROCESSING);
        }
        settlementRepository.saveAll(targets);

        log.info("정산 처리중 전환 완료 - {}건", targets.size());
    }

    /**
     * 매월 10일 00:00 - 지난 달 PROCESSING/DISPUTED 정산을 COMPLETED로 전환
     * - 미처리 이의신청(REQUESTED, REVIEWING)은 REJECTED로 자동 처리
     * - 판매자에게 완료 알림 전송
     * QuartzRunningService에서 호출
     */
    @Transactional
    public void completeProcessingSettlements() {
        YearMonth lastMonth = YearMonth.now().minusMonths(1);
        LocalDateTime start = lastMonth.atDay(1).atStartOfDay();
        LocalDateTime end = lastMonth.atEndOfMonth().atTime(23, 59, 59);

        List<Settlement> targets = settlementRepository
                .findBySettlementStatusInAndSettlementDateBetween(
                        List.of(SettlementStatus.PROCESSING, SettlementStatus.DISPUTED),
                        start, end);

        log.info("정산 완료 전환 시작 - 대상: {}건 ({}월)", targets.size(), lastMonth);

        // 1. 미처리 dispute 일괄 REJECTED
        List<Long> settlementIds = targets.stream().map(Settlement::getId).toList();
        if (!settlementIds.isEmpty()) {
            List<SettlementDispute> pendingDisputes = disputeRepository
                    .findBySettlementIdInAndDisputeStatusIn(
                            settlementIds,
                            List.of(DisputeStatus.REQUESTED, DisputeStatus.REVIEWING));

            for (SettlementDispute d : pendingDisputes) {
                d.setDisputeStatus(DisputeStatus.REJECTED);
                d.setAdminMemo("정산 완료 기한 경과로 자동 반려");
                d.setResolvedAt(LocalDateTime.now());
            }
            disputeRepository.saveAll(pendingDisputes);
            log.info("미처리 이의신청 자동 반려 - {}건", pendingDisputes.size());
        }

        // 2. 정산 완료 + 알림
        for (Settlement s : targets) {
            s.setSettlementStatus(SettlementStatus.COMPLETED);

            Member seller = s.getSeller();
            notificationService.notifyUser(
                    buildNotice("SYSTEM", seller.getEmail(),
                            "SETTLEMENT", "정산 완료",
                            lastMonth.getYear() + "년 " + lastMonth.getMonthValue() + "월 정산이 완료되었습니다.",
                            "/mypage/settlement/" + s.getId())
            );
        }
        settlementRepository.saveAll(targets);

        log.info("정산 완료 전환 완료 - {}건", targets.size());
    }


    // 알림 빌더 헬퍼
    private NotificationResponseDto buildNotice(String writerEmail,
                                                String targetEmail,
                                                String type,
                                                String title,
                                                String content,
                                                String linkUrl) {
        return NotificationResponseDto.builder()
                .targetEmail(targetEmail)
                .type(type)
                .title(title)
                .content(content)
                .linkUrl(linkUrl)
                .scope("PRIVATE")
                .important(false)
                .build();
    }


    // 유틸
    private AdminSettlementDetailDto enrichSettlementDetail(AdminSettlementDetailDto detail, Long parentSellerId) {
        // 계좌 정보 세팅
        memberRepository.findById(parentSellerId).ifPresent(p ->
                memberAccountRepository.findByOwnerAndDeletedFalse(p)
                        .ifPresent(acc -> {
                            detail.setBankName(acc.getBankName());
                            detail.setAccountNumber(acc.getAccountNumber());
                        })
        );

        // 이의신청 최신 상태 세팅
        detail.getSubList().forEach(sub ->
                disputeRepository.findBySettlementIdOrderByCreatedAtDesc(sub.getSettlementId())
                        .stream().findFirst()
                        .ifPresent(d -> sub.setLatestDisputeStatus(d.getDisputeStatus()))
        );

        // 조정 메모/일시 세팅
        if (detail.getAdjustmentAmount() != 0) {
            detail.getSubList().stream()
                    .filter(sub -> sub.getAdjustmentAmount() != 0)
                    .findFirst()
                    .ifPresent(sub ->
                            settlementRepository.findById(sub.getSettlementId())
                                    .ifPresent(s -> {
                                        detail.setAdjustmentMemo(s.getAdjustmentMemo());
                                        detail.setAdjustedAt(s.getAdjustedAt());
                                    })
                    );
        }

        return detail;
    }

    private List<Long> resolveSellerIds(Long memberId) {
        return permissionService.getAccessibleSellerIds(memberId);
    }
}