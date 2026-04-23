package com.goodee.b2b.orderment.history;

import com.goodee.b2b.orderment.OrderStatus;
import com.goodee.b2b.orderment.Orderment;
import com.goodee.b2b.orderment.OrdermentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
@Transactional
public class OrdermentHistoryService {
    private final OrdermentRepository ordermentRepository;
    private final OrdermentHistoryRepository ordermentHistoryRepository;

    public void changeOrderStatus(Long orderId,
                                  OrderStatus orderStatus,
                                  Long changedBy,
                                  String changedByRole,
                                  String changeReason) {
        Orderment orderment = ordermentRepository.findByOrderId(orderId)
                .orElseThrow(() -> new IllegalArgumentException("주문서를 찾을 수 없습니다."));

        if (orderment.getOrderStatus() != orderStatus) {
            orderment.setOrderStatus(orderStatus);
        }

        ordermentHistoryRepository.save(OrdermentHistory.builder()
                .orderId(orderId)
                .orderStatus(orderStatus)
                .changedBy(changedBy)
                .changedByRole(changedByRole)
                .changeReason(changeReason)
                .createdAt(LocalDateTime.now())
                .build());
    }



}
