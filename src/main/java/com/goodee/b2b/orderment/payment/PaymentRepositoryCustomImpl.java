package com.goodee.b2b.orderment.payment;

import com.goodee.b2b.delivery.entity.QRefund;
import com.goodee.b2b.delivery.enums.RefundStatus;
import com.goodee.b2b.orderment.QOrderment;
import com.goodee.b2b.search.SearchKeywordNormalizer;
import com.querydsl.core.BooleanBuilder;
import com.querydsl.core.types.Projections;
import com.querydsl.core.types.dsl.CaseBuilder;
import com.querydsl.core.types.dsl.Expressions;
import com.querydsl.jpa.impl.JPAQueryFactory;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.util.StringUtils;

import java.sql.Timestamp;
import java.util.List;

@RequiredArgsConstructor
public class PaymentRepositoryCustomImpl implements PaymentRepositoryCustom {

    private final JPAQueryFactory queryFactory;
    private final SearchKeywordNormalizer searchKeywordNormalizer;

    @Override
    public Page<AdminRefundListDto> findRefunds(AdminRefundSearchDto searchDto, Pageable pageable) {
        QRefund refund = QRefund.refund;
        QOrderment orderment = QOrderment.orderment;
        QPayment payment = QPayment.payment;

        BooleanBuilder where = new BooleanBuilder();

        // 환불 대기: Refund.APPROVED + Payment.COMPLETED
        // 환불 완료: Payment.CANCELED or PARTIALLY_CANCELED
        if ("PENDING".equals(searchDto.getRefundState())) {
            where.and(refund.refundStatus.eq(RefundStatus.APPROVED));
            where.and(payment.paymentStatus.eq(PaymentStatus.COMPLETED));
        } else if ("COMPLETED".equals(searchDto.getRefundState())) {
            where.and(payment.paymentStatus.in(
                    PaymentStatus.CANCELED, PaymentStatus.PARTIALLY_CANCELED));
        } else {
            // 전체: 환불 대기 + 환불 완료
            where.and(refund.refundStatus.eq(RefundStatus.APPROVED)
                    .and(payment.paymentStatus.eq(PaymentStatus.COMPLETED))
                    .or(payment.paymentStatus.in(
                            PaymentStatus.CANCELED, PaymentStatus.PARTIALLY_CANCELED)));
        }

        if (StringUtils.hasText(searchDto.getBuyerName()))
            where.and(orderment.buyerName.containsIgnoreCase(searchDto.getBuyerName()));
        if (StringUtils.hasText(searchDto.getSellerName()))
            where.and(orderment.sellerName.containsIgnoreCase(searchDto.getSellerName()));
        if (StringUtils.hasText(searchDto.getProductName())) {
            String normalizedProductName = searchKeywordNormalizer.normalize(searchDto.getProductName());
            if (normalizedProductName != null) {
                where.and(orderment.productName.contains(normalizedProductName));
            }
        }
        if (searchDto.getStartDate() != null)
            where.and(refund.updated.goe(Timestamp.valueOf(searchDto.getStartDate().atStartOfDay())));
        if (searchDto.getEndDate() != null)
            where.and(refund.updated.loe(Timestamp.valueOf(searchDto.getEndDate().atTime(23, 59, 59))));

        // refundState 표현식
        var refundStateExpr = new CaseBuilder()
                .when(payment.paymentStatus.eq(PaymentStatus.COMPLETED)).then("PENDING")
                .otherwise("COMPLETED");

        List<AdminRefundListDto> content = queryFactory
                .select(Projections.constructor(AdminRefundListDto.class,
                        refund.id,
                        orderment.orderId,
                        orderment.buyerName,
                        orderment.sellerName,
                        Expressions.stringTemplate("coalesce({0}, {1})", orderment.productDisplayName, orderment.productName),
                        refund.refundAmount,
                        orderment.paymentMethod,
                        orderment.paymentId,
                        refundStateExpr,
                        refund.updated
                ))
                .from(refund)
                .join(orderment).on(orderment.orderId.eq(refund.ordermentId))
                .join(payment).on(payment.orderId.eq(orderment.orderId))
                .where(where)
                .orderBy(refund.updated.desc())
                .offset(pageable.getOffset())
                .limit(pageable.getPageSize())
                .fetch();

        Long total = queryFactory
                .select(refund.id.count())
                .from(refund)
                .join(orderment).on(orderment.orderId.eq(refund.ordermentId))
                .join(payment).on(payment.orderId.eq(orderment.orderId))
                .where(where)
                .fetchOne();

        return new PageImpl<>(content, pageable, total == null ? 0 : total);
    }

    @Override
    public long countRefundByState(String state) {
        QRefund refund = QRefund.refund;
        QOrderment orderment = QOrderment.orderment;
        QPayment payment = QPayment.payment;

        BooleanBuilder where = new BooleanBuilder();

        if ("PENDING".equals(state)) {
            where.and(refund.refundStatus.eq(RefundStatus.APPROVED));
            where.and(payment.paymentStatus.eq(PaymentStatus.COMPLETED));
        } else if ("COMPLETED".equals(state)) {
            where.and(payment.paymentStatus.in(
                    PaymentStatus.CANCELED, PaymentStatus.PARTIALLY_CANCELED));
        } else {
            where.and(refund.refundStatus.eq(RefundStatus.APPROVED)
                    .and(payment.paymentStatus.eq(PaymentStatus.COMPLETED))
                    .or(payment.paymentStatus.in(
                            PaymentStatus.CANCELED, PaymentStatus.PARTIALLY_CANCELED)));
        }

        Long count = queryFactory
                .select(refund.id.count())
                .from(refund)
                .join(orderment).on(orderment.orderId.eq(refund.ordermentId))
                .join(payment).on(payment.orderId.eq(orderment.orderId))
                .where(where)
                .fetchOne();

        return count == null ? 0L : count;
    }
}
