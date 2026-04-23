package com.goodee.b2b.member.batch;

import com.goodee.b2b.member.*;
import com.goodee.b2b.orderment.OrdermentRepository;
import com.goodee.b2b.settlement.repository.SettlementRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
@Slf4j
public class GradeBatchService {

    private final OrdermentRepository ordermentRepository;
    private final SettlementRepository settlementRepository;
    private final MemberRepository memberRepository;
    private final BuyerGradeRepository buyerGradeRepository;
    private final SellerGradeRepository sellerGradeRepository;

    public void processGradeUpdate() {
        LocalDateTime end   = LocalDateTime.now()
                .withDayOfMonth(1)
                .withHour(0).withMinute(0).withSecond(0).withNano(0);
        LocalDateTime start = end.minusMonths(3);

        updateBuyerGrades(start, end);
        updateSellerGrades(start, end);

        log.info("등급 업데이트 완료 - 기준기간: {} ~ {}", start, end);
    }

    private void updateSellerGrades(LocalDateTime start, LocalDateTime end) {
        List<Object[]> results = settlementRepository.sumTotalSaleAmountBySellerBetween(start, end);

        SellerGrade noneGrade       = sellerGradeRepository.findByGradeName("NONE").orElseThrow();
        SellerGrade sellerGrade     = sellerGradeRepository.findByGradeName("SELLER").orElseThrow();
        SellerGrade bestSellerGrade = sellerGradeRepository.findByGradeName("BEST_SELLER").orElseThrow();
        SellerGrade popularGrade    = sellerGradeRepository.findByGradeName("POPULAR").orElseThrow();

        // 전체 회원 로드 → seller_id별 부모 ID 매핑 구성
        Map<Long, Long> parentIdBySellerId = buildParentIdMap();

        // 부모 ID 기준으로 매출 합산 (자식 매출도 부모 버킷에 누적)
        Map<Long, Long> totalByParent = new HashMap<>();
        for (Object[] row : results) {
            Long sellerId   = (Long) row[0];
            Long amount     = (Long) row[1];
            Long parentId   = parentIdBySellerId.getOrDefault(sellerId, sellerId);
            totalByParent.merge(parentId, amount, Long::sum);
        }

        // 부모 등급 결정 후, 부모 + 자식 모두에 동일 등급 적용
        for (Map.Entry<Long, Long> entry : totalByParent.entrySet()) {
            Long parentId   = entry.getKey();
            Long total      = entry.getValue();

            SellerGrade newGrade = resolveSellerGrade(total, noneGrade, sellerGrade, bestSellerGrade, popularGrade);

            // 부모 업데이트
            memberRepository.updateSellerGrade(parentId, newGrade);

            // 자식 일괄 업데이트
            String parentEmail = memberRepository.findById(parentId)
                    .map(Member::getEmail)
                    .orElse(null);
            if (parentEmail != null) {
                memberRepository.findByParentsEmail(parentEmail)
                        .forEach(child -> memberRepository.updateSellerGrade(child.getId(), newGrade));
            }
        }

        // 매출 없는 부모 계정 → NONE (자식도 연쇄 적용)
        // 비활성 판매자 ID 목록: Settlement에 없는 부모 계정
        memberRepository.resetSellerGradeForInactiveParents(start, noneGrade);

        log.info("판매자 등급 업데이트 완료 - 부모 그룹 수: {}", totalByParent.size());
    }

    private SellerGrade resolveSellerGrade(Long total,
                                           SellerGrade none, SellerGrade seller, SellerGrade bestSeller, SellerGrade popular) {
        if (total >= 50_000_000) return popular;
        if (total >= 20_000_000) return bestSeller;
        if (total >= 5_000_000)  return seller;
        return none;
    }

    private void updateBuyerGrades(LocalDateTime start, LocalDateTime end) {
        List<Object[]> results = ordermentRepository.sumFinalTotalPriceByBuyerBetween(start, end);

        BuyerGrade noneGrade   = buyerGradeRepository.findByGradeName("NONE").orElseThrow();
        BuyerGrade silverGrade = buyerGradeRepository.findByGradeName("SILVER").orElseThrow();
        BuyerGrade goldGrade   = buyerGradeRepository.findByGradeName("GOLD").orElseThrow();
        BuyerGrade vipGrade    = buyerGradeRepository.findByGradeName("VIP").orElseThrow();

        Map<Long, Long> parentIdByBuyerId = buildParentIdMap();

        Map<Long, Long> totalByParent = new HashMap<>();
        for (Object[] row : results) {
            Long buyerId  = (Long) row[0];
            Long amount   = (Long) row[1];
            Long parentId = parentIdByBuyerId.getOrDefault(buyerId, buyerId);
            totalByParent.merge(parentId, amount, Long::sum);
        }

        for (Map.Entry<Long, Long> entry : totalByParent.entrySet()) {
            Long parentId = entry.getKey();
            Long total    = entry.getValue();

            BuyerGrade newGrade = resolveBuyerGrade(total, noneGrade, silverGrade, goldGrade, vipGrade);

            memberRepository.updateBuyerGrade(parentId, newGrade);

            String parentEmail = memberRepository.findById(parentId)
                    .map(Member::getEmail)
                    .orElse(null);
            if (parentEmail != null) {
                memberRepository.findByParentsEmail(parentEmail)
                        .forEach(child -> memberRepository.updateBuyerGrade(child.getId(), newGrade));
            }
        }

        memberRepository.resetBuyerGradeForInactive(start, noneGrade);

        log.info("구매자 등급 업데이트 완료 - 부모 그룹 수: {}", totalByParent.size());
    }

    private BuyerGrade resolveBuyerGrade(Long total,
                                         BuyerGrade none, BuyerGrade silver, BuyerGrade gold, BuyerGrade vip) {
        if (total >= 50_000_000) return vip;
        if (total >= 20_000_000) return gold;
        if (total >= 5_000_000)  return silver;
        return none;
    }


    private Map<Long, Long> buildParentIdMap() {
        List<Member> all = memberRepository.findAll();

        // 이메일 → ID 역인덱스 (부모 조회용)
        Map<String, Long> idByEmail = all.stream()
                .collect(Collectors.toMap(Member::getEmail, Member::getId, (a, b) -> a));

        Map<Long, Long> parentIdBySellerId = new HashMap<>();
        for (Member m : all) {
            if (m.getParentsEmail() != null) {
                Long parentId = idByEmail.get(m.getParentsEmail());
                if (parentId != null) {
                    parentIdBySellerId.put(m.getId(), parentId);
                } else {
                    // 부모 계정이 없는 예외 상황 → 자기 자신을 루트로
                    parentIdBySellerId.put(m.getId(), m.getId());
                    log.warn("부모 계정을 찾을 수 없음 - childId: {}, parentsEmail: {}", m.getId(), m.getParentsEmail());
                }
            } else {
                parentIdBySellerId.put(m.getId(), m.getId());
            }
        }
        return parentIdBySellerId;
    }
}