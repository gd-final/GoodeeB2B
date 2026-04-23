package com.goodee.b2b.delivery.service;

import com.goodee.b2b.delivery.dto.PostTrackingResponseDto;
import com.goodee.b2b.delivery.dto.RefundRequestDto;
import com.goodee.b2b.delivery.dto.RefundTrackingRegisterDto;
import com.goodee.b2b.delivery.entity.Delivery;
import com.goodee.b2b.delivery.entity.Refund;
import com.goodee.b2b.delivery.enums.DeliveryStatus;
import com.goodee.b2b.delivery.enums.RefundStatus;
import com.goodee.b2b.delivery.repository.DeliveryRepository;
import com.goodee.b2b.delivery.repository.RefundRepository;
import com.goodee.b2b.member.Member;
import com.goodee.b2b.member.MemberRepository;
import com.goodee.b2b.orderment.Orderment;
import com.goodee.b2b.orderment.OrdermentRepository;
import com.goodee.b2b.security.CustomUserDetails;
import com.goodee.b2b.settlement.service.SettlementService;
import com.goodee.b2b.utils.notification.NotificationResponseDto;
import com.goodee.b2b.utils.notification.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class RefundService {

    private final RefundRepository refundRepository;
    private final DeliveryRepository deliveryRepository;
    private final PostTrackingService postTrackingService;
    private final SettlementService settlementService;
    private final OrdermentRepository ordermentRepository;
    private final MemberRepository memberRepository;
    private final NotificationService notificationService;


    // 반품 신청 (구매자)
    public void requestRefund(CustomUserDetails user, RefundRequestDto dto) {
        Delivery delivery = deliveryRepository.findWithDetailById(dto.getDeliveryId())
                .orElseThrow(() -> new IllegalArgumentException("배송 정보를 찾을 수 없습니다."));


        if (delivery.getStatusCode() != DeliveryStatus.DELIVERED) {
            throw new IllegalStateException("배달 완료 상태에서만 반품 신청이 가능합니다.");
        }

        if (refundRepository.existsByDeliveryIdAndDeliveryItemId(
                dto.getDeliveryId(), dto.getDeliveryItemId())) {
            throw new IllegalStateException("이미 반품 신청된 항목입니다.");
        }

        Refund refund = Refund.builder()
                .ordermentId(delivery.getOrdermentId())
                .deliveryId(dto.getDeliveryId())
                .deliveryItemId(dto.getDeliveryItemId())
                .deliveryType(dto.getDeliveryType())
                .reason(dto.getReason())
                .refundQuantity(dto.getRefundQuantity())
                .build();

        refundRepository.save(refund);

        delivery.setStatusCode(DeliveryStatus.REFUND_IN_PROGRESS);

        // 판매자에게 반품 신청 알림
        Orderment order = ordermentRepository.findByOrderId(delivery.getOrdermentId())
                .orElseThrow(() -> new IllegalArgumentException("주문 정보를 찾을 수 없습니다."));

        Member seller = memberRepository.findById(order.getSellerId())
                .orElseThrow(() -> new IllegalArgumentException("판매자 정보를 찾을 수 없습니다."));

        notificationService.notifyUser(
                buildNotice(order.getBuyerEmail(), seller.getEmail(),
                        "REFUND", "반품 신청 접수",
                        "구매자가 상품 반품을 신청했습니다. 사유: " + dto.getReason(),
                        "/mypage/delivery/seller/detail?deliveryId=" + dto.getDeliveryId())
        );

    }

    // 회수 운송장 등록 (판매자)
    public void registerRefundTracking(RefundTrackingRegisterDto dto) {
        Refund refund = refundRepository.findById(dto.getRefundId())
                .orElseThrow(() -> new IllegalArgumentException("반품 정보를 찾을 수 없습니다."));

        if (refund.getRefundStatus() != RefundStatus.REQUESTED) {
            throw new IllegalStateException("반품 신청 상태에서만 회수 운송장 등록이 가능합니다.");
        }

        if (refund.getTrackingNumber() != null) {
            throw new IllegalStateException("이미 회수 운송장이 등록된 반품입니다.");
        }

        refund.setTrackingNumber(dto.getTrackingNumber());
        refund.setCarrier(dto.getCarrier());
        refund.setRefundStatus(RefundStatus.COLLECTING);

        try {
            syncRefundTracking(refund.getId());
        } catch (Exception e) {
            log.warn("회수 운송장 등록 후 초기 추적 실패 - refundId: {}", dto.getRefundId(), e);
        }

        // 구매자에게 회수 시작 알림
        Orderment order = ordermentRepository.findByOrderId(refund.getOrdermentId())
                .orElseThrow(() -> new IllegalArgumentException("주문 정보를 찾을 수 없습니다."));

        notificationService.notifyUser(
                buildNotice("SELLER", order.getBuyerEmail(),
                        "REFUND", "반품 회수 시작",
                        "반품 상품 회수가 시작되었습니다. 운송장번호: " + dto.getTrackingNumber(),
                        "/mypage/delivery/detail?deliveryId=" + refund.getDeliveryId())
        );
    }

    public List<PostTrackingResponseDto.DetaileTrackList> getRefundTrackingList(Long refundId) throws Exception {
        Refund refund = refundRepository.findById(refundId)
                .orElseThrow(() -> new IllegalArgumentException("반품 정보를 찾을 수 없습니다."));
        if (refund.getTrackingNumber() == null) return List.of();
        var response = postTrackingService.track(refund.getTrackingNumber());
        var list = response.getTrackInfo() != null ? response.getTrackInfo().getDetaileTrackList() : null;
        return list != null ? list : List.of();
    }

    // 우체국 추적 → 회수 완료 시 REVIEWING 전환
    public void syncRefundTracking(Long refundId) throws Exception {
        Refund refund = refundRepository.findById(refundId)
                .orElseThrow(() -> new IllegalArgumentException("반품 정보를 찾을 수 없습니다."));

        if (refund.getRefundStatus() != RefundStatus.COLLECTING) return;
        if (refund.getTrackingNumber() == null) return;

        var response = postTrackingService.track(refund.getTrackingNumber());
        var trackInfo = response.getTrackInfo();
        if (trackInfo == null) return;

        var details = trackInfo.getDetaileTrackList();
        if (details == null || details.isEmpty()) return;

        var last = details.get(details.size() - 1);

        if (last.getStatus() != null && last.getStatus().startsWith("배달완료")) {

            refund.setRefundStatus(RefundStatus.REVIEWING);

            Orderment order = ordermentRepository.findByOrderId(refund.getOrdermentId())
                    .orElseThrow(() -> new IllegalArgumentException("주문 정보를 찾을 수 없습니다."));

            Member seller = memberRepository.findById(order.getSellerId())
                    .orElseThrow(() -> new IllegalArgumentException("판매자 정보를 찾을 수 없습니다."));

            notificationService.notifyUser(
                    buildNotice("DELIVERY_SYSTEM", seller.getEmail(),
                            "REFUND", "반품 회수 완료",
                            "반품 상품 회수가 완료되었습니다. 검토 후 승인/반려를 결정해주세요.",
                            "/mypage/delivery/seller/detail?deliveryId=" + refund.getDeliveryId())
            );
        }
    }

    // 반품 승인 (판매자) → 환불
    public void approveRefund(Long refundId, Integer refundAmount) {
        Refund refund = getRefundInReviewing(refundId);

        refund.setRefundStatus(RefundStatus.APPROVED);
        refund.setRefundAmount(refundAmount);

        Delivery delivery = deliveryRepository.findById(refund.getDeliveryId())
                .orElseThrow(() -> new IllegalArgumentException("배송 정보를 찾을 수 없습니다."));

        delivery.setStatusCode(DeliveryStatus.REFUNDED);
        deliveryRepository.save(delivery);

        Orderment orderment = ordermentRepository.findById(refund.getOrdermentId())
                .orElseThrow(() -> new IllegalArgumentException("주문 정보를 찾을 수 없습니다."));


        settlementService.createOrUpdateSettlementItem(delivery, orderment.getFinalTotalPrice());
        settlementService.applyRefundDeduction(delivery, refundAmount);

        Orderment order = ordermentRepository.findByOrderId(refund.getOrdermentId())
                .orElseThrow(() -> new IllegalArgumentException("주문 정보를 찾을 수 없습니다."));

        notificationService.notifyUser(
                buildNotice("SELLER", order.getBuyerEmail(),
                        "REFUND", "반품 승인 완료",
                        "반품이 승인되었습니다. 환불 금액: " + String.format("%,d", refundAmount) + "원",
                        "/mypage/delivery/detail?deliveryId=" + refund.getDeliveryId())
        );
    }

    // 반품 반려 (판매자)
    public void rejectRefund(Long refundId, String rejectReason) {
        Refund refund = getRefundInReviewing(refundId);

        refund.setRefundStatus(RefundStatus.REJECTED);
        refund.setRejectReason(rejectReason);

        Delivery delivery = deliveryRepository.findById(refund.getDeliveryId())
                .orElseThrow(() -> new IllegalArgumentException("배송 정보를 찾을 수 없습니다."));

        Orderment orderment = ordermentRepository.findById(refund.getOrdermentId())
                .orElseThrow(() -> new IllegalArgumentException("주문 정보를 찾을 수 없습니다."));

        settlementService.createOrUpdateSettlementItem(delivery, orderment.getFinalTotalPrice());

        Orderment order = ordermentRepository.findByOrderId(refund.getOrdermentId())
                .orElseThrow(() -> new IllegalArgumentException("주문 정보를 찾을 수 없습니다."));

        notificationService.notifyUser(
                buildNotice("SELLER", order.getBuyerEmail(),
                        "REFUND", "반품 반려",
                        "반품 신청이 반려되었습니다. 사유: " + rejectReason,
                        "/mypage/delivery/detail?deliveryId=" + refund.getDeliveryId())
        );

    }


    // 반품 상세 조회
    @Transactional(readOnly = true)
    public Refund getRefund(Long refundId) {
        return refundRepository.findById(refundId)
                .orElseThrow(() -> new IllegalArgumentException("반품 정보를 찾을 수 없습니다."));
    }

    // 배송 기준 반품 목록 (상세 페이지용)
    @Transactional(readOnly = true)
    public List<Refund> getRefundsByDeliveryId(Long deliveryId) {
        return refundRepository.findAllByDeliveryId(deliveryId);
    }

    // ── private 헬퍼 ────────────────────────────────────────────

    private Refund getRefundInReviewing(Long refundId) {
        Refund refund = refundRepository.findById(refundId)
                .orElseThrow(() -> new IllegalArgumentException("반품 정보를 찾을 수 없습니다."));

        if (refund.getRefundStatus() != RefundStatus.REVIEWING) {
            throw new IllegalStateException("검토중 상태에서만 처리 가능합니다.");
        }
        return refund;
    }


    private NotificationResponseDto buildNotice(String writerEmail,
                                                String targetEmail,
                                                String type,
                                                String title,
                                                String content,
                                                String linkUrl) {
        return NotificationResponseDto.builder()
                .targetEmail(targetEmail)
                .type(type)
                .title(title)
                .content(content)
                .linkUrl(linkUrl)
                .scope("PRIVATE")
                .important(false)
                .build();
    }
}