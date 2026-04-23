package com.goodee.b2b.delivery.repository;

import com.goodee.b2b.delivery.dto.DeliveryListDto;
import com.goodee.b2b.delivery.dto.DeliverySearchDto;
import com.goodee.b2b.delivery.entity.Delivery;
import com.goodee.b2b.delivery.enums.DeliveryStatus;
import com.goodee.b2b.security.CustomUserDetails;
import com.querydsl.core.BooleanBuilder;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Map;

public interface DeliveryRepositoryCustom {

    // 주문 상세용 - ordermentId 기준 배송 목록
    List<DeliveryListDto> findAllByOrdermentId(Long ordermentId);

    // 배송 목록
    Page<DeliveryListDto> findAllByScope(BooleanBuilder scopeBuilder,
                                         DeliverySearchDto searchDto,
                                         Pageable pageable);

    // 관리자 - 전체 배송
    Page<DeliveryListDto> findAllForAdmin(DeliverySearchDto searchDto,
                                          Pageable pageable);

    // 스케줄러용
//    List<Delivery> findAllTracking(List<DeliveryStatus> excludeStatuses);

    Map<String, Long> countByStatus(BooleanBuilder builder);
}