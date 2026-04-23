package com.goodee.b2b.orderment;

import com.goodee.b2b.chat.QChatRoom;
import com.goodee.b2b.delivery.entity.QDelivery;
import com.goodee.b2b.delivery.enums.DeliveryStatus;
import com.goodee.b2b.search.SearchKeywordNormalizer;
import com.goodee.b2b.utils.encrypt.EncryptUtil;
import com.querydsl.core.BooleanBuilder;
import com.querydsl.jpa.impl.JPAQuery;
import com.querydsl.jpa.impl.JPAQueryFactory;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;

@Repository
@RequiredArgsConstructor
public class OrdermentRepositoryImpl implements OrdermentRepositoryCustom {
    private final JPAQueryFactory queryFactory;
    private final SearchKeywordNormalizer searchKeywordNormalizer;

    @Override
    public Page<Orderment> searchMyOrders(Long buyerId, OrdermentSearchDto searchDto, Pageable pageable) {
        QOrderment orderment = QOrderment.orderment;

        BooleanBuilder builder = new BooleanBuilder();
        builder.and(orderment.buyerId.eq(buyerId));

        if (searchDto.getStatus() != null) {
            builder.and(orderment.orderStatus.eq(searchDto.getStatus()));
        }

        if (searchDto.getProductName() != null && !searchDto.getProductName().isBlank()) {
            String normalizedProductName = searchKeywordNormalizer.normalize(searchDto.getProductName());
            if (normalizedProductName != null) {
                builder.and(orderment.productName.contains(normalizedProductName));
            }
        }

        if (searchDto.getCreatedFrom() != null) {
            builder.and(orderment.completedAt.goe(Timestamp.valueOf(searchDto.getCreatedFrom().atStartOfDay())));
        }

        if (searchDto.getCreatedTo() != null) {
            LocalDateTime end = searchDto.getCreatedTo().plusDays(1).atStartOfDay();
            builder.and(orderment.completedAt.lt(Timestamp.valueOf(end)));
        }

        List<Orderment> content = queryFactory
                .selectFrom(orderment)
                .where(builder)
                .orderBy(orderment.completedAt.asc())
                .offset(pageable.getOffset())
                .limit(pageable.getPageSize())
                .fetch();

        Long total = queryFactory
                .select(orderment.count())
                .from(orderment)
                .where(builder)
                .fetchOne();

        return new PageImpl<>(content, pageable, total == null ? 0L : total);
    }

    @Override
    public List<OrderHeaderListResponseDto> getMyOrderListNotConfirmed(Long memberId, String role) {
        QOrderment orderment = QOrderment.orderment;
        QChatRoom chatRoom = QChatRoom.chatRoom;

        BooleanBuilder builder = new BooleanBuilder();

        builder.and("BUYER".equals(role) ? orderment.buyerId.eq(memberId) : orderment.sellerId.eq(memberId));
        // 2. 배송 상태 조건 추가 (In 절 활용)
        builder.and(orderment.orderStatus.notIn(OrderStatus.ORDER_COMPLETE, OrderStatus.ORDER_REFUND));

        List<Orderment> list = queryFactory
                .selectFrom(orderment)
                .leftJoin(chatRoom).on(chatRoom.orderment.eq(orderment))
                .where(builder.and(chatRoom.isNull()))
//                .where(builder)
                .orderBy(orderment.completedAt.asc())
                .fetch();

        return list.stream().map(order -> OrderHeaderListResponseDto.builder()
                .orderId(EncryptUtil.encrypt(order.getOrderId().toString()))
                .productName(resolveOrdermentProductDisplayName(order))
                .productDisplayName(resolveOrdermentProductDisplayName(order))
                .nation(order.getNation())
                .quantity(order.getQuantity())
                .finalTotalPrice(order.getFinalTotalPrice())
                .completedAt(order.getCompletedAt())
                .build())
        .toList();
    }

    private String resolveOrdermentProductDisplayName(Orderment orderment) {
        if (orderment == null) {
            return null;
        }
        if (orderment.getProductDisplayName() != null && !orderment.getProductDisplayName().isBlank()) {
            return orderment.getProductDisplayName();
        }
        return orderment.getProductName();
    }


}

