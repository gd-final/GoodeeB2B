package com.goodee.b2b.settlement.repository;

import com.goodee.b2b.delivery.entity.QRefund;
import com.goodee.b2b.delivery.enums.RefundStatus;
import com.goodee.b2b.member.QMember;
import com.goodee.b2b.orderment.QOrderment;
import com.goodee.b2b.product.entity.QProduct;
import com.goodee.b2b.settlement.dto.*;
import com.goodee.b2b.settlement.entity.QSettlement;
import com.goodee.b2b.settlement.entity.QSettlementItem;
import com.goodee.b2b.settlement.enums.DisputeStatus;
import com.goodee.b2b.settlement.enums.SettlementStatus;
import com.querydsl.core.BooleanBuilder;
import com.querydsl.core.Tuple;
import com.querydsl.core.types.Projections;
import com.querydsl.core.types.dsl.CaseBuilder;
import com.querydsl.core.types.dsl.Expressions;
import com.querydsl.core.types.dsl.NumberExpression;
import com.querydsl.jpa.impl.JPAQueryFactory;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.*;

/**
 * 부모-자식 계층 구조의 복잡한 정산 쿼리를 담당하는 Repository 구현체
 * - 부모별 집계 로직
 * - 관리자용 전체 집계 로직
 * - Java 후처리를 통한 계층 구조 병합
 */
@Repository
@RequiredArgsConstructor
@Slf4j
public class SettlementHierarchyRepositoryImpl implements SettlementHierarchyRepository {

    private final JPAQueryFactory queryFactory;

    @Override
    public Page<AdminSettlementListDto> findSettlementsForParent(SettlementSearchDto searchDto,
                                                                 Long parentSellerId,
                                                                 Pageable pageable) {

        QSettlement settlement = QSettlement.settlement;
        QMember seller = QMember.member;
        QMember parent = new QMember("parent");

        // 부모 ID 표현식: 자식이면 부모 ID, 부모면 자신 ID
        var parentId = new CaseBuilder()
                .when(seller.parentsEmail.isNull()).then(seller.id)
                .otherwise(parent.id);

        BooleanBuilder where = new BooleanBuilder();
        where.and(parentId.eq(parentSellerId));
        addSearchConditions(where, searchDto, settlement);

        List<Tuple> rows = queryFactory
                .select(
                        seller.id,
                        seller.name,
                        seller.parentsEmail,
                        parent.id,
                        parent.name,
                        settlement.settlementDate,
                        settlement.totalSaleAmount.sum().longValue(),
                        settlement.commissionFee.sum().longValue(),
                        settlement.adFee.sum().longValue(),
                        settlement.gradeDiscount.sum().longValue(),
                        settlement.refundDeduction.sum().longValue(),
                        settlement.adjustmentAmount.sum().longValue(),
                        settlement.settlementStatus.max(),
                        settlement.paidAt.max()
                )
                .from(settlement)
                .join(settlement.seller, seller)
                .leftJoin(parent).on(parent.email.eq(seller.parentsEmail))
                .where(where)
                .groupBy(seller.id, settlement.settlementDate)
                .orderBy(settlement.settlementDate.desc())
                .fetch();

        List<AdminSettlementListDto> allContent = mergeByParent(rows);
        return paginateInMemory(allContent, pageable);
    }

    @Override
    public Page<AdminSettlementListDto> findSettlementsForAdmin(SettlementSearchDto searchDto,
                                                                Pageable pageable) {

        QSettlement settlement = QSettlement.settlement;
        QMember seller = QMember.member;
        QMember parent = new QMember("parent");

        var parentName = new CaseBuilder()
                .when(seller.parentsEmail.isNull()).then(seller.name)
                .otherwise(parent.name);

        BooleanBuilder where = buildAdminConditions(searchDto, parentName);

        List<Tuple> rows = queryFactory
                .select(
                        seller.id,
                        seller.name,
                        seller.parentsEmail,
                        parent.id,
                        parent.name,
                        settlement.settlementDate,
                        settlement.totalSaleAmount.sum().longValue(),
                        settlement.commissionFee.sum().longValue(),
                        settlement.adFee.sum().longValue(),
                        settlement.gradeDiscount.sum().longValue(),
                        settlement.refundDeduction.sum().longValue(),
                        settlement.adjustmentAmount.sum().longValue(),
                        settlement.settlementStatus.max(),
                        settlement.paidAt.max()
                )
                .from(settlement)
                .join(settlement.seller, seller)
                .leftJoin(parent).on(parent.email.eq(seller.parentsEmail))
                .where(where)
                .groupBy(seller.id, settlement.settlementDate)
                .orderBy(settlement.settlementDate.desc())
                .fetch();

        List<AdminSettlementListDto> allContent = mergeByParent(rows);
        return paginateInMemory(allContent, pageable);
    }

    @Override
    public AdminSettlementDetailDto findSettlementDetailForParent(Long parentSellerId, String yearMonth) {

        QSettlement settlement = QSettlement.settlement;
        QMember seller = QMember.member;
        QMember parent = new QMember("parent");

        LocalDateTime start = LocalDateTime.parse(yearMonth + "-01T00:00:00");
        LocalDateTime end = start.plusMonths(1).minusSeconds(1);

        var parentId = new CaseBuilder()
                .when(seller.parentsEmail.isNull()).then(seller.id)
                .otherwise(parent.id);
        var parentName = new CaseBuilder()
                .when(seller.parentsEmail.isNull()).then(seller.name)
                .otherwise(parent.name);
        var isParentExpr = new CaseBuilder()
                .when(seller.parentsEmail.isNull()).then(1)
                .otherwise(0);

        BooleanBuilder where = new BooleanBuilder();
        where.and(parentId.eq(parentSellerId));
        where.and(settlement.settlementDate.between(start, end));

        // 전체 합계 조회
        Tuple summary = queryFactory
                .select(
                        parentName.max(),
                        settlement.settlementDate.max(),
                        settlement.totalSaleAmount.sum().longValue(),
                        settlement.commissionFee.sum().longValue(),
                        settlement.adFee.sum().longValue(),
                        settlement.gradeDiscount.sum().longValue(),
                        settlement.refundDeduction.sum().longValue(),
                        settlement.adjustmentAmount.sum().longValue()
                )
                .from(settlement)
                .join(settlement.seller, seller)
                .leftJoin(parent).on(parent.email.eq(seller.parentsEmail))
                .where(where)
                .fetchOne();

        if (summary == null) return null;

        // 계산 로직 SettlementCalculator와 일치
        long totalSale = Optional.ofNullable(summary.get(settlement.totalSaleAmount.sum().longValue())).orElse(0L);
        long commissionFee = Optional.ofNullable(summary.get(settlement.commissionFee.sum().longValue())).orElse(0L);
        long adFee = Optional.ofNullable(summary.get(settlement.adFee.sum().longValue())).orElse(0L);
        long gradeDiscount = Optional.ofNullable(summary.get(settlement.gradeDiscount.sum().longValue())).orElse(0L);
        long refundDeduction = Optional.ofNullable(summary.get(settlement.refundDeduction.sum().longValue())).orElse(0L);
        long adjustmentAmount = Optional.ofNullable(summary.get(settlement.adjustmentAmount.sum().longValue())).orElse(0L);
        long settlementAmt = totalSale - commissionFee - adFee + gradeDiscount - refundDeduction + adjustmentAmount;

        // 개별 항목 조회
        NumberExpression<Integer> settlementAmount = SettlementQueryExpressions.settlementAmount(settlement);

        List<AdminSettlementSubDto> subList = queryFactory
                .select(Projections.constructor(AdminSettlementSubDto.class,
                        settlement.id,
                        seller.id,
                        seller.name,
                        isParentExpr,
                        settlement.totalSaleAmount,
                        settlement.commissionFee,
                        settlement.adFee,
                        settlement.gradeDiscount,
                        settlement.refundDeduction,
                        settlement.adjustmentAmount,
                        settlementAmount,
                        settlement.settlementStatus,
                        Expressions.nullExpression(DisputeStatus.class),
                        settlement.paidAt
                ))
                .from(settlement)
                .join(settlement.seller, seller)
                .leftJoin(parent).on(parent.email.eq(seller.parentsEmail))
                .where(where)
                .orderBy(isParentExpr.desc(), seller.name.asc())
                .fetch();

        return new AdminSettlementDetailDto(
                parentSellerId,
                summary.get(parentName.max()),
                summary.get(settlement.settlementDate.max()),
                null, null,  // 계좌 정보는 Service에서 채움
                totalSale, commissionFee, adFee, gradeDiscount, refundDeduction, settlementAmt,
                subList,
                (int) adjustmentAmount,
                null, null   // 조정 메모, 일시는 Service에서 채움
        );
    }

    @Override
    public Map<String, Long> countByStatusForParent(Long parentSellerId) {
        QSettlement settlement = QSettlement.settlement;
        QMember seller = QMember.member;
        QMember parent = new QMember("parent");

        var parentId = new CaseBuilder()
                .when(seller.parentsEmail.isNull()).then(seller.id)
                .otherwise(parent.id);

        List<Tuple> result = queryFactory
                .select(settlement.settlementStatus, settlement.id.count())
                .from(settlement)
                .join(settlement.seller, seller)
                .leftJoin(parent).on(parent.email.eq(seller.parentsEmail))
                .where(parentId.eq(parentSellerId))
                .groupBy(settlement.settlementStatus)
                .fetch();

        return buildStatusCountMap(result);
    }

    @Override
    public Map<String, Long> countByStatusForAdmin() {
        QSettlement settlement = QSettlement.settlement;

        List<Tuple> result = queryFactory
                .select(settlement.settlementStatus, settlement.id.count())
                .from(settlement)
                .groupBy(settlement.settlementStatus)
                .fetch();

        return buildStatusCountMap(result);
    }

    /**
     * 부모별로 데이터 병합 (Java 후처리)
     */
    private List<AdminSettlementListDto> mergeByParent(List<Tuple> rows) {
        QSettlement settlement = QSettlement.settlement;
        QMember seller = QMember.member;
        QMember parent = new QMember("parent");

        Map<String, AdminSettlementListDto> map = new LinkedHashMap<>();

        for (Tuple row : rows) {
            String parentsEmail = row.get(seller.parentsEmail);
            Long pId = parentsEmail == null ? row.get(seller.id) : row.get(parent.id);
            String pNm = parentsEmail == null ? row.get(seller.name) : row.get(parent.name);
            LocalDateTime date = row.get(settlement.settlementDate);

            String key = pId + "_" + (date != null ? date.toLocalDate() : "");

            long sale = Optional.ofNullable(row.get(settlement.totalSaleAmount.sum().longValue())).orElse(0L);
            long comm = Optional.ofNullable(row.get(settlement.commissionFee.sum().longValue())).orElse(0L);
            long ad = Optional.ofNullable(row.get(settlement.adFee.sum().longValue())).orElse(0L);
            long disc = Optional.ofNullable(row.get(settlement.gradeDiscount.sum().longValue())).orElse(0L);
            long refund = Optional.ofNullable(row.get(settlement.refundDeduction.sum().longValue())).orElse(0L);
            long adjust = Optional.ofNullable(row.get(settlement.adjustmentAmount.sum().longValue())).orElse(0L);
            long settle = sale - comm - ad + disc - refund + adjust;

            SettlementStatus status = row.get(settlement.settlementStatus.max());
            LocalDateTime paidAt = row.get(settlement.paidAt.max());

            if (map.containsKey(key)) {
                AdminSettlementListDto existing = map.get(key);
                existing.setTotalSaleAmount(existing.getTotalSaleAmount() + sale);
                existing.setSettlementAmount(existing.getSettlementAmount() + settle);
            } else {
                map.put(key, new AdminSettlementListDto(
                        pId, pNm, date, sale, settle, status, paidAt
                ));
            }
        }

        return new ArrayList<>(map.values());
    }

    /**
     * 메모리에서 페이징 처리
     */
    private Page<AdminSettlementListDto> paginateInMemory(List<AdminSettlementListDto> allContent, Pageable pageable) {
        int total = allContent.size();
        int start = (int) pageable.getOffset();
        int end = Math.min(start + pageable.getPageSize(), total);
        List<AdminSettlementListDto> content = start >= total ? List.of() : allContent.subList(start, end);

        return new PageImpl<>(content, pageable, total);
    }

    /**
     * 검색 조건 추가
     */
    private void addSearchConditions(BooleanBuilder where, SettlementSearchDto searchDto, QSettlement settlement) {
        if (searchDto.getStatus() != null) {
            where.and(settlement.settlementStatus.eq(searchDto.getStatus()));
        }
        if (searchDto.getStartDate() != null) {
            where.and(settlement.settlementDate.goe(searchDto.getStartDate()));
        }
        if (searchDto.getEndDate() != null) {
            where.and(settlement.settlementDate.loe(searchDto.getEndDate()));
        }
        if (searchDto.getMinSaleAmount() != null) {
            where.and(settlement.totalSaleAmount.goe(searchDto.getMinSaleAmount()));
        }
        if (searchDto.getMaxSaleAmount() != null) {
            where.and(settlement.totalSaleAmount.loe(searchDto.getMaxSaleAmount()));
        }
    }

    /**
     * 관리자용 검색 조건
     */
    private BooleanBuilder buildAdminConditions(SettlementSearchDto searchDto,
                                                com.querydsl.core.types.dsl.StringExpression parentName) {
        QSettlement settlement = QSettlement.settlement;

        BooleanBuilder where = new BooleanBuilder();

        if (searchDto.getStatus() != null) {
            where.and(settlement.settlementStatus.eq(searchDto.getStatus()));
        }
        if (searchDto.getStartDate() != null) {
            where.and(settlement.settlementDate.goe(searchDto.getStartDate()));
        }
        if (searchDto.getEndDate() != null) {
            where.and(settlement.settlementDate.loe(searchDto.getEndDate()));
        }
        if (searchDto.getMinSaleAmount() != null) {
            where.and(settlement.totalSaleAmount.goe(searchDto.getMinSaleAmount()));
        }
        if (searchDto.getMaxSaleAmount() != null) {
            where.and(settlement.totalSaleAmount.loe(searchDto.getMaxSaleAmount()));
        }
        if (StringUtils.hasText(searchDto.getSellerName())) {
            where.and(parentName.startsWithIgnoreCase(searchDto.getSellerName()));
        }

        return where;
    }

    /**
     * 상태별 카운트 맵 생성
     */
    private Map<String, Long> buildStatusCountMap(List<Tuple> result) {
        QSettlement settlement = QSettlement.settlement;

        Map<String, Long> counts = new HashMap<>();
        long total = 0L;
        for (Tuple tuple : result) {
            SettlementStatus status = tuple.get(settlement.settlementStatus);
            Long count = tuple.get(settlement.id.count());
            if (status != null && count != null) {
                counts.put(status.name(), count);
                total += count;
            }
        }
        counts.put("total", total);
        return counts;
    }


//    @Override
//    public Page<SettlementItemDto> findSettlementItemsForParent(Long parentSellerId,
//                                                                String yearMonth,
//                                                                Long sellerId,
//                                                                String productName,
//                                                                LocalDateTime confirmedFrom,
//                                                                LocalDateTime confirmedTo,
//                                                                Boolean refunded,
//                                                                Pageable pageable) {
//
//        QSettlement settlement = QSettlement.settlement;
//        QSettlementItem settlementItem = QSettlementItem.settlementItem;
//        QMember seller = QMember.member;
//        QMember parent = new QMember("parent");
//        QOrderment orderment = QOrderment.orderment;
//        QProduct product = QProduct.product;
//        QRefund refund = QRefund.refund;
//
//        var parentId = new CaseBuilder()
//                .when(seller.parentsEmail.isNull()).then(seller.id)
//                .otherwise(parent.id);
//
//        LocalDateTime monthStart = LocalDateTime.parse(yearMonth + "-01T00:00:00");
//        LocalDateTime monthEnd = monthStart.plusMonths(1).minusSeconds(1);
//
//        BooleanBuilder where = new BooleanBuilder();
//        where.and(parentId.eq(parentSellerId));
//        where.and(settlement.settlementDate.between(monthStart, monthEnd));
//
//        if (sellerId != null) {
//            where.and(seller.id.eq(sellerId));
//        }
//
//        // ★ 상품명 검색 — 정규화 적용
//        if (StringUtils.hasText(productName)) {
//            String normalized = productName
//                    .replaceAll("\\s+", "")
//                    .toUpperCase();
//            where.and(product.name.contains(normalized));
//        }
//
//        if (confirmedFrom != null) {
//            where.and(orderment.completedAt.goe(java.sql.Timestamp.valueOf(confirmedFrom)));
//        }
//        if (confirmedTo != null) {
//            where.and(orderment.completedAt.loe(java.sql.Timestamp.valueOf(confirmedTo)));
//        }
//        if (refunded != null) {
//            if (refunded) {
//                where.and(refund.refundStatus.eq(RefundStatus.APPROVED));
//            } else {
//                where.and(refund.refundStatus.isNull()
//                        .or(refund.refundStatus.ne(RefundStatus.APPROVED)));
//            }
//        }
//
//        List<SettlementItemDto> content = queryFactory
//                .select(Projections.constructor(SettlementItemDto.class,
//                        settlementItem.id,
//                        orderment.orderId,
//                        product.name,
//                        product.displayName,            // ← 추가
//                        settlementItem.totalSaleAmount,
//                        orderment.completedAt,
//                        refund.refundAmount
//                ))
//                .from(settlementItem)
//                .join(settlementItem.settlement, settlement)
//                .join(settlement.seller, seller)
//                .leftJoin(parent).on(parent.email.eq(seller.parentsEmail))
//                .join(settlementItem.orderment, orderment)
//                .join(settlementItem.product, product)
//                .leftJoin(refund).on(refund.ordermentId.eq(orderment.orderId)
//                        .and(refund.refundStatus.eq(RefundStatus.APPROVED)))
//                .where(where)
//                .orderBy(orderment.completedAt.desc())
//                .offset(pageable.getOffset())
//                .limit(pageable.getPageSize())
//                .fetch();
//
//        Long total = queryFactory
//                .select(settlementItem.id.count())
//                .from(settlementItem)
//                .join(settlementItem.settlement, settlement)
//                .join(settlement.seller, seller)
//                .leftJoin(parent).on(parent.email.eq(seller.parentsEmail))
//                .join(settlementItem.orderment, orderment)
//                .join(settlementItem.product, product)
//                .leftJoin(refund).on(refund.ordermentId.eq(orderment.orderId)
//                        .and(refund.refundStatus.eq(RefundStatus.APPROVED)))
//                .where(where)
//                .fetchOne();
//
//        return new PageImpl<>(content, pageable, total == null ? 0 : total);
//    }

    @Override
    public Page<SettlementItemDto> findSettlementItemsForParent(Long parentSellerId,
                                                                String yearMonth,
                                                                Long sellerId,
                                                                String productName,
                                                                LocalDateTime confirmedFrom,
                                                                LocalDateTime confirmedTo,
                                                                Boolean refunded,
                                                                Pageable pageable) {

        QSettlement settlement = QSettlement.settlement;
        QSettlementItem settlementItem = QSettlementItem.settlementItem;
        QMember seller = QMember.member;
        QMember parent = new QMember("parent");
        QOrderment orderment = QOrderment.orderment;
        QRefund refund = QRefund.refund;

        var parentId = new CaseBuilder()
                .when(seller.parentsEmail.isNull()).then(seller.id)
                .otherwise(parent.id);

        LocalDateTime monthStart = LocalDateTime.parse(yearMonth + "-01T00:00:00");
        LocalDateTime monthEnd = monthStart.plusMonths(1).minusSeconds(1);

        BooleanBuilder where = new BooleanBuilder();
        where.and(parentId.eq(parentSellerId));
        where.and(settlement.settlementDate.between(monthStart, monthEnd));

        if (sellerId != null) {
            where.and(seller.id.eq(sellerId));
        }

        // ★ 스냅샷 기반 상품명 검색
        if (StringUtils.hasText(productName)) {
            String normalized = productName
                    .replaceAll("\\s+", "")
                    .toUpperCase();
            where.and(orderment.productName.contains(normalized));
        }

        if (confirmedFrom != null) {
            where.and(orderment.completedAt.goe(java.sql.Timestamp.valueOf(confirmedFrom)));
        }
        if (confirmedTo != null) {
            where.and(orderment.completedAt.loe(java.sql.Timestamp.valueOf(confirmedTo)));
        }
        if (refunded != null) {
            if (refunded) {
                where.and(refund.refundStatus.eq(RefundStatus.APPROVED));
            } else {
                where.and(refund.refundStatus.isNull()
                        .or(refund.refundStatus.ne(RefundStatus.APPROVED)));
            }
        }

        List<SettlementItemDto> content = queryFactory
                .select(Projections.constructor(SettlementItemDto.class,
                        settlementItem.id,
                        orderment.orderId,
                        orderment.productName,
                        orderment.productDisplayName,
                        settlementItem.totalSaleAmount,
                        orderment.completedAt,
                        refund.refundAmount
                ))
                .from(settlementItem)
                .join(settlementItem.settlement, settlement)
                .join(settlement.seller, seller)
                .leftJoin(parent).on(parent.email.eq(seller.parentsEmail))
                .join(settlementItem.orderment, orderment)
                .leftJoin(refund).on(refund.ordermentId.eq(orderment.orderId)
                        .and(refund.refundStatus.eq(RefundStatus.APPROVED)))
                .where(where)
                .orderBy(orderment.completedAt.desc())
                .offset(pageable.getOffset())
                .limit(pageable.getPageSize())
                .fetch();

        Long total = queryFactory
                .select(settlementItem.id.count())
                .from(settlementItem)
                .join(settlementItem.settlement, settlement)
                .join(settlement.seller, seller)
                .leftJoin(parent).on(parent.email.eq(seller.parentsEmail))
                .join(settlementItem.orderment, orderment)
                .leftJoin(refund).on(refund.ordermentId.eq(orderment.orderId)
                        .and(refund.refundStatus.eq(RefundStatus.APPROVED)))
                .where(where)
                .fetchOne();

        return new PageImpl<>(content, pageable, total == null ? 0 : total);
    }


}