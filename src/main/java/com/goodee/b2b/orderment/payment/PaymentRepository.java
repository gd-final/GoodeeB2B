package com.goodee.b2b.orderment.payment;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long>, PaymentRepositoryCustom {
    boolean existsByOrderIdAndPaymentStatus(Long orderId, PaymentStatus paymentStatus);

    Optional<Payment> findByOrderId(Long orderId);
}
