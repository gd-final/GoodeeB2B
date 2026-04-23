package com.goodee.b2b.delivery.repository;

import com.goodee.b2b.delivery.dto.DeliveryListDto;
import com.goodee.b2b.delivery.dto.QDeliveryListDto;
import com.goodee.b2b.delivery.dto.DeliverySearchDto;
import com.goodee.b2b.delivery.entity.Delivery;
import com.goodee.b2b.delivery.entity.QDelivery;
import com.goodee.b2b.delivery.entity.QDeliveryHistory;
import com.goodee.b2b.delivery.entity.QRefund;
import com.goodee.b2b.delivery.enums.DeliveryStatus;
import com.goodee.b2b.orderment.QOrderment;
import com.querydsl.core.BooleanBuilder;
import com.querydsl.core.Tuple;
import com.querydsl.jpa.impl.JPAQueryFactory;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.sql.Timestamp;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RequiredArgsConstructor
public class DeliveryRepositoryImpl implements DeliveryRepositoryCustom {

    private final JPAQueryFactory queryFactory;

    private final QDelivery delivery = QDelivery.delivery;
    private final QDeliveryHistory deliveryHistory = QDeliveryHistory.deliveryHistory;
    private final QOrderment orderment = QOrderment.orderment;
    private final QRefund refund = QRefund.refund;

    // 주문 상세용 - ordermentId 기준 배송 목록
    @Override
    public List<DeliveryListDto> findAllByOrdermentId(Long ordermentId) {
        return queryFactory
                .select(new QDeliveryListDto(
                        delivery.id,
                        delivery.ordermentId,
                        delivery.seq,
                        delivery.deliveryType,
                        delivery.trackingNumber,
                        delivery.carrier,
                        delivery.statusCode,
                        delivery.receiverName,
                        delivery.receiveAddress,
                        delivery.deliveryMemo,
                        orderment.productName,
                        orderment.productDisplayName,
                        orderment.buyerName,
                        orderment.sellerName,
                        delivery.confirmedAt,
                        delivery.created,
                        refund.trackingNumber,
                        refund.carrier,
                        refund.refundStatus.stringValue()
                ))
                .from(delivery)
                .join(orderment).on(orderment.orderId.eq(delivery.ordermentId))
                .leftJoin(refund).on(refund.deliveryId.eq(delivery.id))
                .where(delivery.ordermentId.eq(ordermentId))
                .orderBy(delivery.seq.asc())
                .fetch();
    }

    @Override
    public Page<DeliveryListDto> findAllByScope(BooleanBuilder scopeBuilder,
                                                DeliverySearchDto searchDto,
                                                Pageable pageable) {
        BooleanBuilder builder = scopeBuilder.and(commonSearch(searchDto));
        return fetchPage(builder, pageable);

    }

    // 관리자 - 전체 배송
    @Override
    public Page<DeliveryListDto> findAllForAdmin(DeliverySearchDto searchDto,
                                                 Pageable pageable) {
        BooleanBuilder builder = commonSearch(searchDto);
        return fetchPage(builder, pageable);
    }

    // KPI 카드용 상태별 건수
    @Override
    public Map<String, Long> countByStatus(BooleanBuilder builder) {
        List<Tuple> result = queryFactory
                .select(delivery.statusCode, delivery.count())
                .from(delivery)
                .join(orderment).on(orderment.orderId.eq(delivery.ordermentId))
                .where(builder)
                .groupBy(delivery.statusCode)
                .fetch();

        Map<String, Long> counts = new HashMap<>();
        long total = 0L;
        long ready = 0L;
        long shipping = 0L;
        long done = 0L;
        long returned = 0L;

        for (Tuple row : result) {
            DeliveryStatus status = row.get(delivery.statusCode);
            Long cnt = row.get(delivery.count());
            if (status == null || cnt == null) continue;

            total += cnt;

            switch (status) {
                case READY, PREPARED                          -> ready    += cnt;
                case ACCEPTED                                 -> shipping += cnt;
                case DELIVERED                                -> done     += cnt;
                case RETURNED, REFUND_IN_PROGRESS, REFUNDED  -> returned += cnt;
            }
        }

        counts.put("total",    total);
        counts.put("READY",    ready);
        counts.put("SHIPPING", shipping);
        counts.put("DONE",     done);
        counts.put("RETURN",   returned);

        return counts;
    }

    // ── private ─────────────────────────────────────────────────

    // 공통 검색 조건
    private BooleanBuilder commonSearch(DeliverySearchDto searchDto) {
        BooleanBuilder builder = new BooleanBuilder();
        if (searchDto == null) return builder;


        if (searchDto.getOrdermentId() != null && !searchDto.getOrdermentId().isBlank()) {
            String keyword = searchDto.getOrdermentId().trim();
            try {
                Long ordermentIdValue = Long.parseLong(keyword);
                builder.and(delivery.ordermentId.eq(ordermentIdValue));
            } catch (NumberFormatException e) {
                builder.and(delivery.ordermentId.isNull()); // 숫자가 아니면 결과 없음 처리
            }
        }

        // ★ 상품명 검색 — 입력값 정규화 후 productName(정규화본)과 contains 비교
        if (searchDto.getProductName() != null && !searchDto.getProductName().isBlank()) {
            String normalized = searchDto.getProductName()
                    .replaceAll("\\s+", "")
                    .toUpperCase();
            builder.and(orderment.productName.contains(normalized));
        }

        if (searchDto.getMemberName() != null && !searchDto.getMemberName().isBlank()) {
            builder.and(orderment.buyerName.contains(searchDto.getMemberName()));
        }

        if (searchDto.getBizName() != null && !searchDto.getBizName().isBlank()) {
            builder.and(orderment.sellerName.contains(searchDto.getBizName()));
        }

        List<DeliveryStatus> groupList = searchDto.getStatusGroupList();
        if (groupList != null) {
            builder.and(delivery.statusCode.in(groupList));
        } else if (searchDto.getStatus() != null) {
            builder.and(delivery.statusCode.eq(searchDto.getStatus()));
        }

        if (searchDto.getDeliveryType() != null) {
            builder.and(delivery.deliveryType.eq(searchDto.getDeliveryType()));
        }

        if (searchDto.getCreatedFrom() != null) {
            builder.and(delivery.created.goe(
                    Timestamp.valueOf(searchDto.getCreatedFrom().atStartOfDay())));
        }
        if (searchDto.getCreatedTo() != null) {
            builder.and(delivery.created.loe(
                    Timestamp.valueOf(searchDto.getCreatedTo().atTime(23, 59, 59))));
        }
        if (searchDto.getTrackingNumber() != null && !searchDto.getTrackingNumber().isBlank()) {
            builder.and(delivery.trackingNumber.contains(searchDto.getTrackingNumber()));
        }

        return builder;
    }

    // 페이징 공통 처리
    private Page<DeliveryListDto> fetchPage(BooleanBuilder builder, Pageable pageable) {
        List<DeliveryListDto> content = queryFactory
                .select(new QDeliveryListDto(
                        delivery.id,
                        delivery.ordermentId,
                        delivery.seq,
                        delivery.deliveryType,
                        delivery.trackingNumber,
                        delivery.carrier,
                        delivery.statusCode,
                        delivery.receiverName,
                        delivery.receiveAddress,
                        delivery.deliveryMemo,
                        orderment.productName,
                        orderment.productDisplayName,
                        orderment.buyerName,
                        orderment.sellerName,
                        delivery.confirmedAt,
                        delivery.created,
                        refund.trackingNumber,
                        refund.carrier,
                        refund.refundStatus.stringValue()
                ))
                .from(delivery)
                .join(orderment).on(orderment.orderId.eq(delivery.ordermentId))
                .leftJoin(refund).on(refund.deliveryId.eq(delivery.id))
                .where(builder)
                .orderBy(delivery.updated.desc(), delivery.id.desc())
                .offset(pageable.getOffset())
                .limit(pageable.getPageSize())
                .fetch();

        Long total = queryFactory
                .select(delivery.count())
                .from(delivery)
                .join(orderment).on(orderment.orderId.eq(delivery.ordermentId))
                .leftJoin(refund).on(refund.deliveryId.eq(delivery.id))
                .where(builder)
                .fetchOne();

        return new PageImpl<>(content, pageable, total != null ? total : 0);
    }
}