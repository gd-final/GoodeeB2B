package com.goodee.b2b.settlement.repository;

import com.goodee.b2b.delivery.entity.QRefund;
import com.goodee.b2b.delivery.enums.RefundStatus;
import com.goodee.b2b.member.QMember;
import com.goodee.b2b.orderment.QOrderment;
import com.goodee.b2b.product.entity.QProduct;
import com.goodee.b2b.settlement.dto.*;
import com.goodee.b2b.settlement.entity.QSettlement;
import com.goodee.b2b.settlement.entity.QSettlementItem;
import com.goodee.b2b.settlement.enums.SettlementStatus;
import com.querydsl.core.BooleanBuilder;
import com.querydsl.core.Tuple;
import com.querydsl.core.types.Projections;
import com.querydsl.core.types.dsl.Expressions;
import com.querydsl.core.types.dsl.NumberExpression;
import com.querydsl.jpa.impl.JPAQueryFactory;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.*;

/**
 * 리팩토링된 SettlementRepositoryCustomImpl
 * - 복잡한 부모-자식 로직은 SettlementHierarchyRepository로 분리
 * - 자식 계정용 단순 쿼리만 담당
 * - QueryExpressions 사용으로 중복 제거
 */
@RequiredArgsConstructor
public class SettlementRepositoryCustomImpl implements SettlementRepositoryCustom {

    private final JPAQueryFactory queryFactory;

    @Override
    public Page<SettlementListDto> searchSettlements(SettlementSearchDto searchDto,
                                                     List<Long> sellerIds,
                                                     Pageable pageable) {

        QSettlement settlement = QSettlement.settlement;
        QMember seller = QMember.member;

        // 공통 표현식 사용
        NumberExpression<Integer> settlementAmount = SettlementQueryExpressions.settlementAmount(settlement);
        BooleanBuilder where = buildConditions(searchDto, sellerIds, settlementAmount);

        List<SettlementListDto> content = queryFactory
                .select(Projections.constructor(SettlementListDto.class,
                        settlement.id,
                        seller.name,
                        settlement.totalSaleAmount,
                        settlementAmount,
                        settlement.settlementStatus,
                        settlement.settlementDate,
                        settlement.paidAt
                ))
                .from(settlement)
                .join(settlement.seller, seller)
                .where(where)
                .orderBy(settlement.settlementDate.desc())
                .offset(pageable.getOffset())
                .limit(pageable.getPageSize())
                .fetch();

        Long total = queryFactory
                .select(settlement.id.countDistinct())
                .from(settlement)
                .join(settlement.seller, seller)
                .where(where)
                .fetchOne();

        return new PageImpl<>(content, pageable, total == null ? 0 : total);
    }

    @Override
    public SettlementDetailDto findSettlementDetail(Long settlementId) {

        QSettlement settlement = QSettlement.settlement;
        QMember seller = QMember.member;

        NumberExpression<Integer> settlementAmount = SettlementQueryExpressions.settlementAmount(settlement);

        return queryFactory
                .select(Projections.constructor(SettlementDetailDto.class,
                        settlement.id,
                        seller.id,
                        seller.name,
                        settlement.totalSaleAmount,
                        settlement.commissionFee,
                        settlement.adFee,
                        settlement.gradeDiscount,
                        settlement.refundDeduction,
                        settlement.adjustmentAmount,
                        settlementAmount,
                        settlement.settlementStatus,
                        settlement.settlementDate,
                        settlement.paidAt,
                        settlement.adjustmentMemo,
                        settlement.adjustedAt
                ))
                .from(settlement)
                .join(settlement.seller, seller)
                .where(settlement.id.eq(settlementId))
                .fetchOne();
    }

//    @Override
//    public Page<SettlementItemDto> searchSettlementItems(Long settlementId,
//                                                         String productName,
//                                                         LocalDateTime confirmedFrom,
//                                                         LocalDateTime confirmedTo,
//                                                         Boolean refunded,
//                                                         Pageable pageable) {
//
//        QSettlementItem settlementItem = QSettlementItem.settlementItem;
//        QOrderment orderment = QOrderment.orderment;
//        QProduct product = QProduct.product;
//        QRefund refund = QRefund.refund;
//
//        BooleanBuilder where = new BooleanBuilder();
//        where.and(settlementItem.settlement.id.eq(settlementId));
//
//        // ★ 상품명 검색 — 정규화 적용
//        if (StringUtils.hasText(productName)) {
//            String normalized = productName
//                    .replaceAll("\\s+", "")
//                    .toUpperCase();
//            where.and(product.name.contains(normalized));
//        }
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
//                        product.displayName,
//                        settlementItem.totalSaleAmount,
//                        orderment.completedAt,
//                        refund.refundAmount
//                ))
//                .from(settlementItem)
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
    public Page<SettlementItemDto> searchSettlementItems(Long settlementId,
                                                         String productName,
                                                         LocalDateTime confirmedFrom,
                                                         LocalDateTime confirmedTo,
                                                         Boolean refunded,
                                                         Pageable pageable) {

        QSettlementItem settlementItem = QSettlementItem.settlementItem;
        QOrderment orderment = QOrderment.orderment;
        // QProduct 제거
        QRefund refund = QRefund.refund;

        BooleanBuilder where = new BooleanBuilder();
        where.and(settlementItem.settlement.id.eq(settlementId));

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
                .join(settlementItem.orderment, orderment)
                .leftJoin(refund).on(refund.ordermentId.eq(orderment.orderId)
                        .and(refund.refundStatus.eq(RefundStatus.APPROVED)))
                .where(where)
                .fetchOne();

        return new PageImpl<>(content, pageable, total == null ? 0 : total);
    }

    @Override
    public Map<String, Long> countByStatus(List<Long> sellerIds) {
        QSettlement settlement = QSettlement.settlement;

        BooleanBuilder where = new BooleanBuilder();
        if (sellerIds != null && !sellerIds.isEmpty()) {
            where.and(settlement.seller.id.in(sellerIds));
        }

        List<Tuple> result = queryFactory
                .select(settlement.settlementStatus, settlement.id.count())
                .from(settlement)
                .where(where)
                .groupBy(settlement.settlementStatus)
                .fetch();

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

    private BooleanBuilder buildConditions(SettlementSearchDto searchDto,
                                           List<Long> sellerIds,
                                           NumberExpression<Integer> settlementAmount) {
        BooleanBuilder where = new BooleanBuilder();
        QSettlement settlement = QSettlement.settlement;
        QMember seller = QMember.member;

        if (sellerIds != null && !sellerIds.isEmpty()) {
            where.and(settlement.seller.id.in(sellerIds));
        }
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
        if (searchDto.getMinSettlementAmount() != null) {
            where.and(settlementAmount.goe(searchDto.getMinSettlementAmount()));
        }
        if (searchDto.getMaxSettlementAmount() != null) {
            where.and(settlementAmount.loe(searchDto.getMaxSettlementAmount()));
        }
        if (StringUtils.hasText(searchDto.getSellerName())) {
            where.and(seller.name.startsWithIgnoreCase(searchDto.getSellerName()));
        }

        return where;
    }


}