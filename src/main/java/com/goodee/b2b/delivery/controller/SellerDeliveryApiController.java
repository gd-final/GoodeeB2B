package com.goodee.b2b.delivery.controller;

import com.goodee.b2b.delivery.dto.DeliveryStatusDto;
import com.goodee.b2b.delivery.dto.RefundTrackingRegisterDto;
import com.goodee.b2b.delivery.dto.TrackingRegisterDto;
import com.goodee.b2b.delivery.entity.Refund;
import com.goodee.b2b.delivery.service.DeliveryService;
import com.goodee.b2b.delivery.service.PostTrackingService;
import com.goodee.b2b.delivery.service.RefundService;
import com.goodee.b2b.security.CustomUserDetails;
import com.goodee.b2b.security.DeliveryAccessValidator;
import com.goodee.b2b.utils.exception.exs.AccessDeniedException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/seller/delivery")
@RequiredArgsConstructor
@Slf4j
public class SellerDeliveryApiController {

    private final DeliveryService deliveryService;
    private final PostTrackingService postTrackingService;
    private final RefundService refundService;
    private final DeliveryAccessValidator deliveryAccessValidator;

    // 배송 상세 조회
    @GetMapping("/{deliveryId}")
    public ResponseEntity<?> getDeliveryStatus(@PathVariable Long deliveryId) {
        try {
            return ResponseEntity.ok(deliveryService.getDeliveryStatus(deliveryId));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        } catch (Exception e) {
            log.error("배송 상세 조회 실패 - deliveryId: {}", deliveryId, e);
            return ResponseEntity.internalServerError().body("서버 오류가 발생했습니다.");
        }
    }

    // 상품 준비 완료
    @PostMapping("/{deliveryId}/prepare")
    public ResponseEntity<?> prepareDelivery(@AuthenticationPrincipal CustomUserDetails user,
                                             @PathVariable Long deliveryId,
                                             @RequestParam String deliveryType) {
        try {
            DeliveryStatusDto delivery = deliveryService.getDeliveryStatus(deliveryId);
            deliveryAccessValidator.validateSellerAccess(user, delivery.getOrdermentId());
            deliveryService.prepareDelivery(deliveryId, deliveryType);
            return ResponseEntity.ok().build();
        } catch (IllegalArgumentException | IllegalStateException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        } catch (AccessDeniedException e) {
            return ResponseEntity.status(403).body(e.getMessage());
        } catch (Exception e) {
            log.error("상품 준비 완료 실패 - deliveryId: {}", deliveryId, e);
            return ResponseEntity.internalServerError().body("서버 오류가 발생했습니다.");
        }
    }

    // 운송장 등록
    @PostMapping("/tracking")
    public ResponseEntity<?> registerTracking(@AuthenticationPrincipal CustomUserDetails user,
                                              @RequestBody TrackingRegisterDto dto) {
        try {
            DeliveryStatusDto delivery = deliveryService.getDeliveryStatus(dto.getDeliveryId());
            deliveryAccessValidator.validateSellerAccess(user, delivery.getOrdermentId());
            deliveryService.registerTracking(dto);
            return ResponseEntity.ok().build();
        } catch (IllegalArgumentException | IllegalStateException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        } catch (AccessDeniedException e) {
            return ResponseEntity.status(403).body(e.getMessage());
        } catch (Exception e) {
            log.error("운송장 등록 실패", e);
            return ResponseEntity.internalServerError().body("서버 오류가 발생했습니다.");
        }
    }

    // 운송장 유효성 검사 (우체국택배 전용)
    @GetMapping("/tracking/validate")
    public ResponseEntity<?> validateTracking(@RequestParam String rgist) {
        try {
            postTrackingService.track(rgist);
            return ResponseEntity.ok().build();
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body("유효하지 않은 운송장 번호입니다.");
        } catch (Exception e) {
            log.error("운송장 유효성 검사 실패 - rgist: {}", rgist, e);
            return ResponseEntity.internalServerError().body("서버 오류가 발생했습니다.");
        }
    }

    @PostMapping("/{deliveryId}/platform-request")
    public ResponseEntity<?> requestPlatform(@AuthenticationPrincipal CustomUserDetails user,
                                             @PathVariable Long deliveryId) {
        try {
            DeliveryStatusDto delivery = deliveryService.getDeliveryStatus(deliveryId);
            deliveryAccessValidator.validateSellerAccess(user, delivery.getOrdermentId());
            deliveryService.requestPlatform(deliveryId);
            return ResponseEntity.ok().build();
        } catch (IllegalArgumentException | IllegalStateException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        } catch (AccessDeniedException e) {
            return ResponseEntity.status(403).body(e.getMessage());
        } catch (Exception e) {
            log.error("플랫폼 위임 요청 실패 - deliveryId: {}", deliveryId, e);
            return ResponseEntity.internalServerError().body("서버 오류가 발생했습니다.");
        }
    }

    // 지도 조회
//    @GetMapping("/{deliveryId}/map")
//    public ResponseEntity<?> getMapData(@PathVariable Long deliveryId) {
//        try {
//            return ResponseEntity.ok(deliveryService.getMapData(deliveryId));
//        } catch (IllegalArgumentException | IllegalStateException e) {
//            return ResponseEntity.badRequest().body(e.getMessage());
//        } catch (Exception e) {
//            log.error("지도 데이터 조회 실패 - deliveryId: {}", deliveryId, e);
//            return ResponseEntity.internalServerError().body("서버 오류가 발생했습니다.");
//        }
//    }

    // 우체국 실시간 추적
    @GetMapping("/{deliveryId}/tracking")
    public ResponseEntity<?> getTracking(@PathVariable Long deliveryId) {
        try {
            return ResponseEntity.ok(deliveryService.getTrackingList(deliveryId));
        } catch (IllegalArgumentException | IllegalStateException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        } catch (Exception e) {
            log.error("배송 추적 조회 실패 - deliveryId: {}", deliveryId, e);
            return ResponseEntity.internalServerError().body("서버 오류가 발생했습니다.");
        }
    }

    // 회수 운송장 등록
    @PostMapping("/refund/tracking")
    public ResponseEntity<?> registerRefundTracking(@AuthenticationPrincipal CustomUserDetails user,
                                                    @RequestBody RefundTrackingRegisterDto dto) {
        try {
            Refund refund = refundService.getRefund(dto.getRefundId());
            DeliveryStatusDto delivery = deliveryService.getDeliveryStatus(refund.getDeliveryId());
            deliveryAccessValidator.validateSellerAccess(user, delivery.getOrdermentId());
            refundService.registerRefundTracking(dto);
            return ResponseEntity.ok().build();
        } catch (IllegalArgumentException | IllegalStateException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        } catch (AccessDeniedException e) {
            return ResponseEntity.status(403).body(e.getMessage());
        } catch (Exception e) {
            log.error("회수 운송장 등록 실패", e);
            return ResponseEntity.internalServerError().body("서버 오류가 발생했습니다.");
        }
    }

    // 반품 승인
    @PostMapping("/refund/{refundId}/approve")
    public ResponseEntity<?> approveRefund(@AuthenticationPrincipal CustomUserDetails user,
                                           @PathVariable Long refundId,
                                           @RequestParam Integer refundAmount) {
        try {
            Refund refund = refundService.getRefund(refundId);
            DeliveryStatusDto delivery = deliveryService.getDeliveryStatus(refund.getDeliveryId());
            deliveryAccessValidator.validateSellerAccess(user, delivery.getOrdermentId());
            refundService.approveRefund(refundId, refundAmount);
            return ResponseEntity.ok().build();
        } catch (IllegalArgumentException | IllegalStateException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        } catch (AccessDeniedException e) {
            return ResponseEntity.status(403).body(e.getMessage());
        } catch (Exception e) {
            log.error("반품 승인 실패 - refundId: {}", refundId, e);
            return ResponseEntity.internalServerError().body("서버 오류가 발생했습니다.");
        }
    }

    // 반품 반려
    @PostMapping("/refund/{refundId}/reject")
    public ResponseEntity<?> rejectRefund(@AuthenticationPrincipal CustomUserDetails user,
                                          @PathVariable Long refundId,
                                          @RequestParam String rejectReason) {
        try {
            Refund refund = refundService.getRefund(refundId);
            DeliveryStatusDto delivery = deliveryService.getDeliveryStatus(refund.getDeliveryId());
            deliveryAccessValidator.validateSellerAccess(user, delivery.getOrdermentId());
            refundService.rejectRefund(refundId, rejectReason);
            return ResponseEntity.ok().build();
        } catch (IllegalArgumentException | IllegalStateException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        } catch (AccessDeniedException e) {
            return ResponseEntity.status(403).body(e.getMessage());
        } catch (Exception e) {
            log.error("반품 반려 실패 - refundId: {}", refundId, e);
            return ResponseEntity.internalServerError().body("서버 오류가 발생했습니다.");
        }
    }
}