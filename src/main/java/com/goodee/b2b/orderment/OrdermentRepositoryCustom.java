package com.goodee.b2b.orderment;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface OrdermentRepositoryCustom {
    Page<Orderment> searchMyOrders(Long buyerId, OrdermentSearchDto searchDto, Pageable pageable);
    List<OrderHeaderListResponseDto> getMyOrderListNotConfirmed(Long memberId, String role);

}
