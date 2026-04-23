package com.goodee.b2b.delivery.controller;

import com.goodee.b2b.delivery.dto.DeliveryStatusDto;
import com.goodee.b2b.delivery.dto.RefundRequestDto;
import com.goodee.b2b.delivery.entity.Refund;
import com.goodee.b2b.delivery.service.DeliveryService;
import com.goodee.b2b.delivery.service.RefundService;
import com.goodee.b2b.security.CustomUserDetails;
import com.goodee.b2b.security.DeliveryAccessValidator;
import com.goodee.b2b.utils.exception.exs.AccessDeniedException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/refund")
@RequiredArgsConstructor
@Slf4j
public class RefundApiController {

    private final RefundService refundService;
    private final DeliveryAccessValidator deliveryAccessValidator;
    private final DeliveryService deliveryService;

    // 반품 신청
    @PostMapping
    public ResponseEntity<?> requestRefund(@AuthenticationPrincipal CustomUserDetails user,
                                           @RequestBody RefundRequestDto dto) {
        try {
            DeliveryStatusDto delivery = deliveryService.getDeliveryStatus(dto.getDeliveryId());
            deliveryAccessValidator.validateBuyerAccess(user, delivery.getOrdermentId());

            refundService.requestRefund(user, dto);

            return ResponseEntity.ok().build();
        } catch (IllegalArgumentException | IllegalStateException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        } catch (AccessDeniedException e) {
            return ResponseEntity.status(403).body(e.getMessage());
        } catch (Exception e) {
            log.error("반품 신청 실패", e);
            return ResponseEntity.internalServerError().body("서버 오류가 발생했습니다.");
        }
    }


    // 회수 운송장 추적 (구매자/판매자/관리자 공통)
    @GetMapping("/{refundId}/tracking")
    public ResponseEntity<?> getRefundTracking(@AuthenticationPrincipal CustomUserDetails user,
                                               @PathVariable Long refundId) {
        try {
            Refund refund = refundService.getRefund(refundId);
            DeliveryStatusDto delivery = deliveryService.getDeliveryStatus(refund.getDeliveryId());

            List<String> authorities = user.getAuthorities().stream()
                    .map(a -> a.getAuthority()).toList();

            if (authorities.contains("ADMIN")) {
                // 관리자 전체 허용
            } else if (authorities.contains("SELLER")) {
                deliveryAccessValidator.validateSellerAccess(user, delivery.getOrdermentId());
            } else {
                deliveryAccessValidator.validateBuyerAccess(user, delivery.getOrdermentId());
            }

            return ResponseEntity.ok(refundService.getRefundTrackingList(refundId));
        } catch (IllegalArgumentException | IllegalStateException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        } catch (AccessDeniedException e) {
            return ResponseEntity.status(403).body(e.getMessage());
        } catch (Exception e) {
            log.error("회수 추적 조회 실패 - refundId: {}", refundId, e);
            return ResponseEntity.internalServerError().body("서버 오류가 발생했습니다.");
        }
    }
}