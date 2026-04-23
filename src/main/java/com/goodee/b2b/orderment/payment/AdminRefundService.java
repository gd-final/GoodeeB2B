package com.goodee.b2b.orderment.payment;

import com.goodee.b2b.delivery.entity.Refund;
import com.goodee.b2b.delivery.repository.RefundRepository;
import com.goodee.b2b.portOne.PortOneService;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class AdminRefundService {

    private final PaymentRepository paymentRepository;
    private final RefundRepository refundRepository;
    private final PortOneService portOneService;

    // 환불 대기 목록 조회
    public Page<AdminRefundListDto> getRefunds(AdminRefundSearchDto searchDto) {
        Pageable pageable = PageRequest.of(searchDto.getPage(), searchDto.getSize());
        return paymentRepository.findRefunds(searchDto, pageable);
    }

    public long countByState(String state) {
        return paymentRepository.countRefundByState(state);
    }

    // 환불 완료 처리
    @Transactional
    public void completeRefund(Long refundId) {
        Refund refund = refundRepository.findById(refundId)
                .orElseThrow(() -> new EntityNotFoundException("환불 정보를 찾을 수 없습니다."));

        Payment payment = paymentRepository.findByOrderId(refund.getOrdermentId())
                .orElseThrow(() -> new EntityNotFoundException("결제 정보를 찾을 수 없습니다."));

        if (refund.getRefundAmount() == null || refund.getRefundAmount() <= 0) {
            throw new IllegalStateException("환불 금액이 올바르지 않습니다.");
        }

        if (payment.getGatewayPaymentId() == null || payment.getGatewayPaymentId().isBlank()) {
            throw new IllegalStateException("포트원 결제 ID가 없습니다.");
        }

        int alreadyCanceled = (payment.getCancelTotalAmount() != null ? payment.getCancelTotalAmount() : 0)
                + (payment.getCancelPartialAmount() != null ? payment.getCancelPartialAmount() : 0);

        int refundableAmount = payment.getPaidAmount() - alreadyCanceled;

        if (refund.getRefundAmount() > refundableAmount) {
            throw new IllegalStateException("환불 가능 금액을 초과했습니다.");
        }

        portOneService.cancelPayment(
                payment.getGatewayPaymentId(),
                refund.getRefundAmount(),
                refundableAmount,
                "환불 완료 처리"
        );

        // 전체 취소 or 부분 취소 판단
//        if (refund.getRefundAmount().equals(payment.getPaidAmount())) {
//            payment.setPaymentStatus(PaymentStatus.CANCELED);
//            payment.setCancelTotalAmount(refund.getRefundAmount());
//        } else {
//            payment.setPaymentStatus(PaymentStatus.PARTIALLY_CANCELED);
//            payment.setCancelPartialAmount(payment.getCancelPartialAmount() + refund.getRefundAmount());
//        }
        // 환불기능 포트원 연동
        if(refund.getRefundAmount().equals(refundableAmount)){
            payment.setPaymentStatus(PaymentStatus.CANCELED);
            payment.setCancelTotalAmount((payment.getCancelTotalAmount() != null ? payment.getCancelTotalAmount() : 0)
                    + refund.getRefundAmount());
        } else {
            payment.setPaymentStatus(PaymentStatus.PARTIALLY_CANCELED);
            payment.setCancelPartialAmount((payment.getCancelPartialAmount() != null ? payment.getCancelPartialAmount() : 0)
                    + refund.getRefundAmount());
        }

        paymentRepository.save(payment);
        log.info("환불 처리 완료 - refundId: {}, orderId: {}, amount: {}",
                refundId, refund.getOrdermentId(), refund.getRefundAmount());
    }
}