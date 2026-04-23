package com.goodee.b2b.delivery.controller;

import com.goodee.b2b.delivery.dto.DeliveryStatusDto;
import com.goodee.b2b.delivery.service.DeliveryService;
import com.goodee.b2b.security.CustomUserDetails;
import com.goodee.b2b.security.DeliveryAccessValidator;
import com.goodee.b2b.utils.exception.exs.AccessDeniedException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/delivery")
@RequiredArgsConstructor
@Slf4j
public class DeliveryApiController {

    private final DeliveryService deliveryService;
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

    // 구매 확정
    @PostMapping("/{deliveryId}/confirm")
    public ResponseEntity<?> confirmDelivery(@AuthenticationPrincipal CustomUserDetails user,
                                             @PathVariable Long deliveryId) {
        try {
            DeliveryStatusDto delivery = deliveryService.getDeliveryStatus(deliveryId);
            deliveryAccessValidator.validateBuyerAccess(user, delivery.getOrdermentId());
            deliveryService.confirmDelivery(deliveryId);
            return ResponseEntity.ok().build();
        } catch (IllegalArgumentException | IllegalStateException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        } catch (AccessDeniedException e) {
            return ResponseEntity.status(403).body(e.getMessage());
        } catch (Exception e) {
            log.error("구매 확정 실패 - deliveryId: {}", deliveryId, e);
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
}