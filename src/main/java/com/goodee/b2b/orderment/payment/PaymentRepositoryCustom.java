package com.goodee.b2b.orderment.payment;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface PaymentRepositoryCustom {

    Page<AdminRefundListDto> findRefunds(AdminRefundSearchDto searchDto, Pageable pageable);

    long countRefundByState(String state);
}