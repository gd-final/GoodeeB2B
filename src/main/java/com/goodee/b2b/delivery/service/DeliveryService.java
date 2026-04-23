// service/DeliveryService.java
package com.goodee.b2b.delivery.service;

import com.goodee.b2b.chat.ChatRoomRepository;
import com.goodee.b2b.chat.ChatService;
import com.goodee.b2b.delivery.dto.DeliveryCreateDto;
import com.goodee.b2b.delivery.dto.DeliveryListDto;
import com.goodee.b2b.delivery.dto.DeliveryMapDto;
import com.goodee.b2b.delivery.dto.DeliveryStatusDto;
import com.goodee.b2b.delivery.dto.PostTrackingResponseDto;
import com.goodee.b2b.delivery.dto.TrackingRegisterDto;
import com.goodee.b2b.delivery.dto.DeliverySearchDto;
import com.goodee.b2b.delivery.entity.Delivery;
import com.goodee.b2b.delivery.entity.DeliveryHistory;
import com.goodee.b2b.delivery.entity.DeliveryItem;
import com.goodee.b2b.delivery.enums.DeliveryItemStatus;
import com.goodee.b2b.delivery.enums.DeliveryStatus;
import com.goodee.b2b.delivery.enums.DeliveryType;
import com.goodee.b2b.delivery.repository.DeliveryHistoryRepository;
import com.goodee.b2b.delivery.repository.DeliveryItemRepository;
import com.goodee.b2b.delivery.repository.DeliveryRepository;
import com.goodee.b2b.estimate.EstimateItem;
import com.goodee.b2b.estimate.EstimateItemRepository;
import com.goodee.b2b.member.Member;
import com.goodee.b2b.member.MemberRepository;
import com.goodee.b2b.orderment.OrderStatus;
import com.goodee.b2b.orderment.Orderment;
import com.goodee.b2b.orderment.OrdermentRepository;
import com.goodee.b2b.orderment.history.OrdermentHistoryService;
import com.goodee.b2b.security.CustomUserDetails;
import com.goodee.b2b.settlement.service.SettlementService;
import com.goodee.b2b.utils.encrypt.EncryptUtil;
import com.goodee.b2b.utils.notification.NotificationResponseDto;
import com.goodee.b2b.utils.notification.NotificationService;
import com.querydsl.core.BooleanBuilder;
import com.goodee.b2b.orderment.QOrderment;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class DeliveryService {

    private final DeliveryRepository deliveryRepository;
    private final DeliveryItemRepository deliveryItemRepository;
    private final MemberRepository memberRepository;
    private final OrdermentRepository ordermentRepository;
    private final PostTrackingService postTrackingService;
    private final EstimateItemRepository estimateItemRepository;
    private final ChatRoomRepository chatRoomRepository;
    private final SettlementService settlementService;
    private final OrdermentHistoryService ordermentHistoryService;
    private final NotificationService notificationService;
    private final DeliveryHistoryRepository deliveryHistoryRepository;
    private final ChatService chatService;

    private final QOrderment orderment = QOrderment.orderment;

    // 배송 생성 (주문 승인 시 자동 호출)
    public void createDelivery(DeliveryCreateDto dto) {
        Delivery delivery = Delivery.builder()
                .ordermentId(dto.getOrdermentId())
                .seq(dto.getSeq())
                .deliveryType(dto.getDeliveryType())
                .receiverName(dto.getReceiverName())
                .receiverZipcode(dto.getReceiverZipcode())
                .receiveAddress(dto.getReceiveAddress())
                .addressId(dto.getAddressId())
                .deliveryMemo(dto.getDeliveryMemo())
                .senderName(dto.getSenderName())
                .sendAddress(dto.getSendAddress())
                .build();

        deliveryRepository.save(delivery);

        List<DeliveryItem> items = dto.getItems().stream()
                .map(item -> DeliveryItem.builder()
                        .delivery(delivery)
                        .estimateItemId(item.getEstimateItemId())
                        .quantity(item.getQuantity())
                        .build())
                .toList();
        deliveryItemRepository.saveAll(items);

        saveHistory(delivery, DeliveryStatus.READY, null, null);

        log.info("배송 생성 완료 - ordermentId: {}, seq: {}", dto.getOrdermentId(), dto.getSeq());
    }

    // 상품 준비 완료 (판매자)
    public void prepareDelivery(Long deliveryId, String deliveryType) {
        Delivery delivery = deliveryRepository.findWithDetailById(deliveryId)
                .orElseThrow(() -> new IllegalArgumentException("배송 정보를 찾을 수 없습니다."));

        if (delivery.getStatusCode() != DeliveryStatus.READY) {
            throw new IllegalStateException("배송 준비 상태에서만 상품 준비 완료 처리가 가능합니다.");
        }

        delivery.setDeliveryType(DeliveryType.valueOf(deliveryType));
        delivery.setStatusCode(DeliveryStatus.PREPARED);
        saveHistory(delivery, DeliveryStatus.PREPARED, null, null);

        // 구매자에게 상품 준비 완료 알림
        Orderment order = ordermentRepository.findByOrderId(delivery.getOrdermentId())
                .orElseThrow(() -> new IllegalArgumentException("주문 정보를 찾을 수 없습니다."));

        log.info("prepareDelivery.order: {}", order);
        notificationService.notifyUser(
                buildNotice("SELLER", order.getBuyerEmail(),
                        "DELIVERY", "상품 준비 완료",
                        "주문하신 상품의 준비가 완료되었습니다. 곧 발송 예정입니다.",
                        "/mypage/delivery/detail?deliveryId=" + delivery.getId())
        );

        log.info("상품 준비 완료 - deliveryId: {}, deliveryType: {}", deliveryId, deliveryType);
    }

    // 운송장 등록 (판매자 or 관리자)
    public void registerTracking(TrackingRegisterDto dto) {
        Delivery delivery = deliveryRepository.findWithDetailById(dto.getDeliveryId())
                .orElseThrow(() -> new IllegalArgumentException("배송 정보를 찾을 수 없습니다."));

        if (delivery.getTrackingNumber() != null) {
            throw new IllegalStateException("이미 운송장이 등록된 배송입니다.");
        }

        delivery.setTrackingNumber(dto.getTrackingNumber());
        delivery.setCarrier(dto.getCarrier());
        delivery.setStatusCode(DeliveryStatus.ACCEPTED);

        deliveryItemRepository.updateStatusByDeliveryId(
                delivery.getId(), DeliveryItemStatus.IN_DELIVERY);

        // 주문서 변경 로직(배송중으로 변환)
        ordermentHistoryService.changeOrderStatus(
                delivery.getOrdermentId(),
                OrderStatus.ORDER_DELIVERY,
                null,
                "SYSTEM",
                "운송장 등록 후 배송중으로 변경되었습니다."
        );

        saveHistory(delivery, DeliveryStatus.ACCEPTED, null, null);

        try {
            syncTrackingStatus(delivery);
        } catch (Exception e) {
            log.warn("운송장 등록 후 초기 추적 실패 - deliveryId: {}, trackingNumber: {}",
                    delivery.getId(), dto.getTrackingNumber(), e);
        }

        // 구매자에게 배송 시작 알림
        Orderment order = ordermentRepository.findByOrderId(delivery.getOrdermentId())
                .orElseThrow(() -> new IllegalArgumentException("주문 정보를 찾을 수 없습니다."));
        log.info("registerTracking.order: {}", order);
        notificationService.notifyUser(
                buildNotice("SELLER", order.getBuyerEmail(),
                        "DELIVERY", "상품 발송 완료",
                        "주문하신 상품이 발송되었습니다. 운송장번호: " + dto.getTrackingNumber(),
                        "/mypage/delivery/detail?deliveryId=" + delivery.getId())
        );

        log.info("운송장 등록 완료 - deliveryId: {}, trackingNumber: {}",
                dto.getDeliveryId(), dto.getTrackingNumber());
    }

    public void requestPlatform(Long deliveryId) {
        Delivery delivery = deliveryRepository.findWithDetailById(deliveryId)
                .orElseThrow(() -> new IllegalArgumentException("배송 정보를 찾을 수 없습니다."));

        if (delivery.getStatusCode() != DeliveryStatus.PREPARED) {
            throw new IllegalStateException("상품 준비완료 상태에서만 요청 가능합니다.");
        }

        delivery.setDeliveryType(DeliveryType.PLATFORM);
        log.info("플랫폼 위임 요청 완료 - deliveryId: {}", deliveryId);
    }

    // 주문 상세용 - ordermentId 기준 배송 목록
    @Transactional(readOnly = true)
    public List<DeliveryListDto> getDeliveryListByOrdermentId(Long ordermentId) {
        return deliveryRepository.findAllByOrdermentId(ordermentId);
    }

    // 권한 기반 배송 목록 조회 (배송 현황 페이지)
    @Transactional(readOnly = true)
    public Page<DeliveryListDto> getDeliveryList(CustomUserDetails user,
                                                 DeliverySearchDto searchDto,
                                                 Pageable pageable) {
        BooleanBuilder builder = buildScopeBuilder(user, searchDto.getRole());
        return deliveryRepository.findAllByScope(builder, searchDto, pageable);
    }

    // 관리자 - 전체 배송 목록
    @Transactional(readOnly = true)
    public Page<DeliveryListDto> getDeliveryListForAdmin(DeliverySearchDto searchDto,
                                                         Pageable pageable) {
        return deliveryRepository.findAllForAdmin(searchDto, pageable);
    }

    // ── KPI 카드용 상태별 건수 ──────────────────────────────────

    // 일반 유저 (권한별 범위 적용)
    @Transactional(readOnly = true)
    public Map<String, Long> getStatusCounts(CustomUserDetails user, String role) {
        BooleanBuilder builder = buildScopeBuilder(user, role);
        return deliveryRepository.countByStatus(builder);
    }

    // 관리자 (전체 범위 — 빈 builder)
    @Transactional(readOnly = true)
    public Map<String, Long> getStatusCountsForAdmin() {
        return deliveryRepository.countByStatus(new BooleanBuilder());
    }

    // ── 배송 상세 조회 ─────────────────────────────────────────

    @Transactional(readOnly = true)
    public DeliveryStatusDto getDeliveryStatus(Long deliveryId) {
        Delivery delivery = deliveryRepository.findWithDetailById(deliveryId)
                .orElseThrow(() -> new IllegalArgumentException("배송 정보를 찾을 수 없습니다."));

        // histories는 별도 조회 (MultipleBagFetch 방지)
        List<DeliveryHistory> histories = deliveryHistoryRepository
                .findByDeliveryIdOrderByCreatedAsc(deliveryId);

        List<Long> estimateItemIds = delivery.getItems().stream()
                .map(DeliveryItem::getEstimateItemId)
                .toList();

        Map<Long, EstimateItem> estimateItemMap = estimateItemRepository
                .findAllByIdIn(estimateItemIds)
                .stream()
                .collect(Collectors.toMap(EstimateItem::getId, e -> e));

        Orderment orderment = ordermentRepository.findByOrderId(delivery.getOrdermentId())
                .orElseThrow(() -> new IllegalArgumentException("주문 정보를 찾을 수 없습니다."));

        return DeliveryStatusDto.from(delivery, histories, estimateItemMap, orderment.getFinalTotalPrice());
    }

    // 구매 확정
    public void confirmDelivery(Long deliveryId) {
        Delivery delivery = deliveryRepository.findWithDetailById(deliveryId)
                .orElseThrow(() -> new IllegalArgumentException("배송 정보를 찾을 수 없습니다."));

        if (delivery.getStatusCode() != DeliveryStatus.DELIVERED) {
            throw new IllegalStateException("배달 완료 상태에서만 구매 확정이 가능합니다.");
        }

        delivery.setConfirmedAt(new Timestamp(System.currentTimeMillis()));

        deliveryItemRepository.updateStatusByDeliveryId(
                delivery.getId(), DeliveryItemStatus.DELIVERED);

        saveHistory(delivery, DeliveryStatus.DELIVERED, null, null);

        // 정산 서비스에 구매 확정 정보 전달
        settlementService.createOrUpdateSettlementItem(delivery);

        // 판매자에게 구매 확정 알림
        Orderment order = ordermentRepository.findByOrderId(delivery.getOrdermentId())
                .orElseThrow(() -> new IllegalArgumentException("주문 정보를 찾을 수 없습니다."));

        // 채팅방 있으면 종료해야함, Orderment 얻어온 거 훔쳐써야지
        chatRoomRepository.findByOrdermentOrderId(delivery.getOrdermentId()).ifPresent(
                room -> {
                    chatService.closeChatRoom(order.getBuyerId(), EncryptUtil.encrypt(room.getId().toString()));
                });

        // 판매자 이메일은 Member 테이블에서 조회해야 함
        Member seller = memberRepository.findById(order.getSellerId())
                .orElseThrow(() -> new IllegalArgumentException("판매자 정보를 찾을 수 없습니다."));
        log.info("confirmDelivery.order: {}", order);
        notificationService.notifyUser(
                buildNotice(order.getBuyerEmail(), seller.getEmail(),
                        "DELIVERY", "구매 확정 완료",
                        "구매자가 상품 수령을 확정했습니다. 정산이 진행됩니다.",
                        "/mypage/delivery/seller/detail?deliveryId=" + delivery.getId())
        );

        log.info("구매 확정 완료 - deliveryId: {}", deliveryId);
    }

    // 지도용 데이터 조회
    @Transactional(readOnly = true)
    public DeliveryMapDto getMapData(Long deliveryId) throws Exception {
        Delivery delivery = deliveryRepository.findById(deliveryId)
                .orElseThrow(() -> new IllegalArgumentException("배송 정보를 찾을 수 없습니다."));

        if (delivery.getTrackingNumber() == null) {
            throw new IllegalStateException("운송장이 등록되지 않은 배송입니다.");
        }

        return postTrackingService.getMapData(
                delivery.getTrackingNumber(),
                delivery.getReceiveAddress()
        );
    }

    // 우체국 API → DB 상태 동기화
    public void syncTrackingStatus(Delivery delivery) throws Exception {
        if (delivery.getTrackingNumber() == null) return;
        if (delivery.getStatusCode() == DeliveryStatus.DELIVERED) return;

        PostTrackingResponseDto response = postTrackingService.track(delivery.getTrackingNumber());
        PostTrackingResponseDto.TrackInfo trackInfo = response.getTrackInfo();
        if (trackInfo == null) return;

        List<PostTrackingResponseDto.DetaileTrackList> details = trackInfo.getDetaileTrackList();
        if (details == null || details.isEmpty()) return;

        var last = details.get(details.size() - 1);
        DeliveryStatus newStatus = mapToDeliveryStatus(last.getStatus());

        if (newStatus != null && newStatus != delivery.getStatusCode()) {
            delivery.setStatusCode(newStatus);
            saveHistory(delivery, newStatus, last.getLocation(), null);

            // 배송 완료 시 구매자에게 알림
            if (newStatus == DeliveryStatus.DELIVERED) {
                Orderment order = ordermentRepository.findByOrderId(delivery.getOrdermentId())
                        .orElseThrow(() -> new IllegalArgumentException("주문 정보를 찾을 수 없습니다."));

                log.info("syncTrackingStatus.order: {}", order);
                notificationService.notifyUser(
                        buildNotice("DELIVERY_SYSTEM", order.getBuyerEmail(),
                                "DELIVERY", "배송 완료",
                                "주문하신 상품이 배송 완료되었습니다. 구매 확정을 진행해 주세요.",
                                "/mypage/delivery/detail?deliveryId=" + delivery.getId())
                );
            }

            log.info("배송 상태 업데이트 - deliveryId: {}, status: {}",
                    delivery.getId(), newStatus);
        }
    }

    @Transactional(readOnly = true)
    public List<PostTrackingResponseDto.DetaileTrackList> getTrackingList(Long deliveryId) throws Exception {
        Delivery delivery = deliveryRepository.findById(deliveryId)
                .orElseThrow(() -> new IllegalArgumentException("배송 정보를 찾을 수 없습니다."));

        if (delivery.getTrackingNumber() == null) {
            throw new IllegalStateException("운송장이 등록되지 않은 배송입니다.");
        }

        PostTrackingResponseDto response = postTrackingService.track(delivery.getTrackingNumber());
        List<PostTrackingResponseDto.DetaileTrackList> list =
                response.getTrackInfo() != null ? response.getTrackInfo().getDetaileTrackList() : null;

        return list != null ? list : List.of();
    }


    public void syncAllInProgressTrackings() {
        List<Delivery> targets = deliveryRepository.findInProgressPostDeliveries();
        log.info("우체국 배송 추적 동기화 시작 - 대상: {}건", targets.size());

        int success = 0;
        int failed = 0;

        for (Delivery delivery : targets) {
            try {
                syncTrackingStatus(delivery);
                success++;
            } catch (Exception e) {
                failed++;
                log.warn("배송 추적 동기화 실패 - deliveryId: {}, trackingNumber: {}",
                        delivery.getId(), delivery.getTrackingNumber(), e);
            }
        }

        log.info("우체국 배송 추적 동기화 완료 - 성공: {}, 실패: {}", success, failed);
    }

    /**
     * 배송 완료 후 3일이 지났는데 구매확정 안 된 배송들을 자동 확정.
     * ServiceScheduler에서 주기적으로 호출.
     */
    public void autoConfirmDeliveries() {
        LocalDateTime threshold = LocalDateTime.now().minusDays(3);
        List<Delivery> targets = deliveryRepository.findAutoConfirmTargets(threshold);
        log.info("구매 자동 확정 시작 - 대상: {}건", targets.size());

        int success = 0;
        int failed = 0;

        for (Delivery delivery : targets) {
            try {
                confirmDelivery(delivery.getId());
                success++;
            } catch (Exception e) {
                failed++;
                log.warn("구매 자동 확정 실패 - deliveryId: {}", delivery.getId(), e);
            }
        }

        log.info("구매 자동 확정 완료 - 성공: {}, 실패: {}", success, failed);
    }

    // ── private 헬퍼 ────────────────────────────────────────────

    private BooleanBuilder buildScopeBuilder(CustomUserDetails user, String role) {
        Long memberId = user.getMemberId();
        List<String> authorities = getAuthorities(user);
        BooleanBuilder builder = new BooleanBuilder();

        if (user.isParent()) {
            List<Long> allIds = getAllIds(user);
            if ("BUY".equals(role)) {
                builder.and(orderment.buyerId.in(allIds));
            } else if ("SELL".equals(role)) {
                builder.and(orderment.sellerId.in(allIds));
            } else {
                if (authorities.contains("FULL_RIGHT")) {
                    builder.and(orderment.buyerId.in(allIds)
                            .or(orderment.sellerId.in(allIds)));
                } else {
                    BooleanBuilder orBuilder = new BooleanBuilder();
                    if (authorities.contains("BUYER")) {
                        orBuilder.or(orderment.buyerId.in(allIds));
                    }
                    if (authorities.contains("SELLER")) {
                        orBuilder.or(orderment.sellerId.in(allIds));
                    }
                    builder.and(orBuilder);
                }
            }
        } else {
            if ("BUY".equals(role)) {
                builder.and(orderment.buyerId.eq(memberId));
            } else if ("SELL".equals(role)) {
                builder.and(orderment.sellerId.eq(memberId));
            } else {
                if (authorities.contains("FULL_RIGHT")) {
                    builder.and(orderment.buyerId.eq(memberId)
                            .or(orderment.sellerId.eq(memberId)));
                } else {
                    BooleanBuilder orBuilder = new BooleanBuilder();
                    if (authorities.contains("BUYER")) {
                        orBuilder.or(orderment.buyerId.eq(memberId));
                    }
                    if (authorities.contains("SELLER")) {
                        orBuilder.or(orderment.sellerId.eq(memberId));
                    }
                    builder.and(orBuilder);
                }
            }
        }

        return builder;
    }

    // 부모 + 자식 ids 추출
    private List<Long> getAllIds(CustomUserDetails user) {
        List<Member> children = memberRepository.findByParentsEmail(user.getUsername());
        List<Long> allIds = new ArrayList<>(
                children.stream().map(Member::getId).toList());
        allIds.add(user.getMemberId());
        return allIds;
    }

    // 권한 문자열 목록 추출
    private List<String> getAuthorities(CustomUserDetails user) {
        return user.getAuthorities().stream()
                .map(a -> a.getAuthority())
                .toList();
    }

    private void saveHistory(Delivery delivery, DeliveryStatus status,
                             String location, String failReason) {
        DeliveryHistory history = DeliveryHistory.builder()
                .delivery(delivery)
                .statusCode(status)
                .location(location)
                .failReason(failReason)
                .build();
        delivery.getHistories().add(history);
    }

    private DeliveryStatus mapToDeliveryStatus(String apiStatus) {
        if (apiStatus == null) return null;
        String s = apiStatus.trim();
        if (s.startsWith("접수"))                    return DeliveryStatus.ACCEPTED;
        if (s.startsWith("배달완료"))                return DeliveryStatus.DELIVERED;
        if (s.startsWith("반송"))                    return DeliveryStatus.RETURNED;
        return null;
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