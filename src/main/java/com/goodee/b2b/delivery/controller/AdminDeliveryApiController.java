package com.goodee.b2b.delivery.controller;

import com.goodee.b2b.delivery.dto.RefundTrackingRegisterDto;
import com.goodee.b2b.delivery.dto.TrackingRegisterDto;
import com.goodee.b2b.delivery.service.DeliveryService;
import com.goodee.b2b.delivery.service.PostTrackingService;
import com.goodee.b2b.delivery.service.RefundService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/delivery")
@RequiredArgsConstructor
@Slf4j
public class AdminDeliveryApiController {

    private final DeliveryService deliveryService;
    private final PostTrackingService postTrackingService;
    private final RefundService refundService;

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

    // 운송장 등록
    @PostMapping("/tracking")
    public ResponseEntity<?> registerTracking(@RequestBody TrackingRegisterDto dto) {
        try {
            deliveryService.registerTracking(dto);
            return ResponseEntity.ok().build();
        } catch (IllegalArgumentException | IllegalStateException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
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

    // 구매 확정 강제 처리
    @PostMapping("/{deliveryId}/confirm")
    public ResponseEntity<?> confirmDelivery(@PathVariable Long deliveryId) {
        try {
            deliveryService.confirmDelivery(deliveryId);
            return ResponseEntity.ok().build();
        } catch (IllegalArgumentException | IllegalStateException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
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



}