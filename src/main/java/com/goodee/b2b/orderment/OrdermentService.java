package com.goodee.b2b.orderment;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.goodee.b2b.delivery.dto.DeliveryCreateDto;
import com.goodee.b2b.delivery.enums.DeliveryStatus;
import com.goodee.b2b.delivery.enums.DeliveryType;
import com.goodee.b2b.delivery.enums.RefundStatus;
import com.goodee.b2b.delivery.repository.DeliveryRepository;
import com.goodee.b2b.delivery.repository.RefundRepository;
import com.goodee.b2b.delivery.service.DeliveryService;
import com.goodee.b2b.estimate.Estimate;
import com.goodee.b2b.estimate.EstimateItem;
import com.goodee.b2b.estimate.EstimateItemRepository;
import com.goodee.b2b.estimate.EstimateRepository;
import com.goodee.b2b.estimate.EstimateStatus;
import com.goodee.b2b.member.Member;
import com.goodee.b2b.member.MemberRepository;
import com.goodee.b2b.orderment.history.OrdermentHistoryRepository;
import com.goodee.b2b.orderment.history.OrdermentHistoryService;
import com.goodee.b2b.orderment.payment.PaymentMethod;
import com.goodee.b2b.portOne.PaymentCompleteRequest;
import com.goodee.b2b.product.entity.OptionValue;
import com.goodee.b2b.product.entity.Product;
import com.goodee.b2b.product.entity.ProductOption;
import com.goodee.b2b.product.repository.OptionValueRepository;
import com.goodee.b2b.product.repository.ProductOptionRepository;
import com.goodee.b2b.product.repository.ProductRepository;
import com.goodee.b2b.utils.notification.NotificationResponseDto;
import com.goodee.b2b.utils.notification.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import com.goodee.b2b.estimate.EstimateItemDto;
import org.springframework.transaction.annotation.Transactional;
import com.goodee.b2b.orderment.history.OrdermentHistory;


import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class OrdermentService {
    private final EstimateRepository estimateRepository;
    private final MemberRepository memberRepository;
    private final ProductRepository productRepository;
    private final OrdermentRepository ordermentRepository;
    private final ObjectMapper objectMapper;
    private final ProductOptionRepository productOptionRepository;
    private final EstimateItemRepository estimateItemRepository;
    private final OptionValueRepository optionValueRepository;
    private final DeliveryService deliveryService;
    private final OrdermentHistoryRepository ordermentHistoryRepository;
    private final OrdermentHistoryService ordermentHistoryService;
    private final DeliveryRepository deliveryRepository;
    private final RefundRepository refundRepository;
    private final NotificationService notificationService;


    // 메인 진입 메서드
    // 주문 생성 시작점
    // 견적서를 통해서 주문서를 만듬
    @Transactional
    public OrderDto createOrderFromEstimate(Long estimateId, String buyerEmail, PaymentCompleteRequest req) {

        Estimate estimate = estimateRepository.findById(estimateId)
                .orElseThrow(() -> new IllegalArgumentException("견적서를 찾을 수 없습니다."));

        if (!estimate.getBuyer().getEmail().equals(buyerEmail)) {
            throw new IllegalArgumentException("해당 견적서로 주문할 권한이 없습니다.");
        }

        if (estimate.getEstimateStatus() != EstimateStatus.APPROVED) {
            throw new IllegalArgumentException("승인된 견적서만 주문할 수 있습니다.");
        }

        if (ordermentRepository.existsByEstimateId(estimate.getEstimateId())) {
            throw new IllegalArgumentException("이미 주문이 생성된 견적서입니다.");
        }

        validateEstimate(estimate, buyerEmail);

        List<EstimateItem> estimateItems = estimateItemRepository.findByEstimateId(estimate.getEstimateId());

        if (estimateItems == null || estimateItems.isEmpty()) {
            throw new IllegalArgumentException("주문할 견적 상세 항목이 없습니다.");
        }

        validateDeliveries(req.getDeliveries(), estimate, estimateItems);

//        OrderDeliveryRequestDto primaryDelivery = req.getDeliveries().get(0);

        Member seller = memberRepository.findById(estimate.getSeller().getId())
                .orElseThrow(() -> new IllegalArgumentException("판매자 정보를 찾을 수 없습니다."));

        String snapshotItems = writeJson(estimateItems);

        int totalSalePrice = estimate.getSellerSalePrice() + estimate.getSalePrice();

        Orderment order = Orderment.builder()
                .estimateId(estimate.getEstimateId())
                .buyerId(estimate.getBuyer().getId())
                .sellerId(estimate.getSeller().getId())
                .productId(estimate.getProduct().getId())
                .productName(estimate.getProductName())
                .productDisplayName(resolveEstimateProductDisplayName(estimate))
                .nation(resolveEstimateNation(estimate))
                .productImage(estimate.getProductImg())
                .optionSummary(buildOrderOptionSummary(estimateItems))
                .quantity(estimate.getTotalQuantity())
                .baseUnitPrice(estimate.getUnitPrice())
                .optionAddPrice(sumOptionAddPrice(estimateItems))
                .supplyPrice(estimate.getSupplyPrice())
                .vat(estimate.getVat())
                .salePrice(totalSalePrice)
                .totalPrice(estimate.getTotalPrice())
                .finalTotalPrice(estimate.getFinalTotalPrice() != null ? estimate.getFinalTotalPrice() : estimate.getTotalPrice())
                .snapshotItems(snapshotItems)
                .buyerName(estimate.getManagerName())
                .sellerName(estimate.getSeller().getName())
                .companyName(estimate.getCompanyName())
                .buyerEmail(estimate.getEmail())
                .buyerPhone(estimate.getPhone())
//                .receiverName(primaryDelivery.getReceiverName())
//                .receiverPhone(primaryDelivery.getReceiverPhone())
//                .receiverZip(primaryDelivery.getReceiverZip())
//                .receiverAddress(primaryDelivery.getReceiverAddress())
//                .receiverDetailAddress(primaryDelivery.getReceiverDetailAddress())
//                .deliveryMemoType(primaryDelivery.getDeliveryMemoType())
//                .deliveryMemo(primaryDelivery.getDeliveryMemo())
                .paymentMethod(PaymentMethod.valueOf(req.getPaymentMethod()))
                .bankName(req.getBankName())
                .depositorName(req.getDepositorName())
                .paymentId(req.getPaymentId())
                .orderStatus(OrderStatus.ORDER_APPROVED)
                .completedAt(new Timestamp(System.currentTimeMillis()))
                .build();

        Orderment savedOrder = ordermentRepository.save(order);

        for (int i = 0; i < req.getDeliveries().size(); i++) {
            OrderDeliveryRequestDto deliveryRequest = req.getDeliveries().get(i);

            List<DeliveryCreateDto.DeliveryItemRequest> deliveryItems = deliveryRequest.getItems().stream()
                    .map(item -> DeliveryCreateDto.DeliveryItemRequest.builder()
                            .estimateItemId(item.getEstimateItemId())
                            .quantity(item.getQuantity())
                            .build())
                    .toList();

            DeliveryCreateDto deliveryDto = DeliveryCreateDto.builder()
                    .ordermentId(savedOrder.getOrderId())
                    .seq(i + 1)
                    .deliveryType(DeliveryType.SELF)
                    .receiverName(deliveryRequest.getReceiverName())
                    .receiverZipcode(deliveryRequest.getReceiverZip())
                    .receiveAddress(deliveryRequest.getReceiverAddress() + " " + deliveryRequest.getReceiverDetailAddress())
                    .deliveryMemo(deliveryRequest.getDeliveryMemo())
                    .senderName(seller.getName())
                    .sendAddress(seller.getBizAddress())
                    .items(deliveryItems)
                    .build();

            deliveryService.createDelivery(deliveryDto);
        }

        ordermentHistoryService.changeOrderStatus(
                savedOrder.getOrderId(),
                OrderStatus.ORDER_APPROVED,
                estimate.getBuyer().getId(),
                "BUYER",
                "견적 승인 후 주문 생성"
        );

        return toDto(savedOrder);
    }


    // 결제 완료시 판매자에게 알림
    @Transactional
    public void notifySellerPaymentCompleted(Long orderId) {
        Orderment order = ordermentRepository.findByOrderId(orderId)
                .orElseThrow(() -> new IllegalArgumentException("주문 정보를 찾을 수 없습니다."));

        Member seller = memberRepository.findById(order.getSellerId())
                .orElseThrow(() -> new IllegalArgumentException("판매자 정보를 찾을 수 없습니다."));

        if (seller.getEmail() == null || seller.getEmail().isBlank()) {
            return;
        }

        String productName = order.getProductDisplayName() != null && !order.getProductDisplayName().isBlank()
                ? order.getProductDisplayName()
                : order.getProductName();

        notificationService.notifyUser(
                NotificationResponseDto.builder()
                        .targetEmail(seller.getEmail())
                        .type("ORDER")
                        .title("결제가 완료되었습니다.")
                        .content("주문번호 " + order.getOrderId() + "번, [" + productName + "] 결제가 완료되었습니다.")
                        .linkUrl("/mypage/delivery/seller")
                        .scope("PRIVATE")
                        .important(true)
                        .build()
        );
    }


    private OrderDto toDto(Orderment order) {
        return OrderDto.builder()
                .orderId(order.getOrderId())
                .estimateId(order.getEstimateId())
                .productId(order.getProductId())
                .buyerName(order.getBuyerName())
                .productName(resolveOrdermentProductDisplayName(order))
                .productDisplayName(resolveOrdermentProductDisplayName(order))
                .nation(order.getNation())
                .productImage(order.getProductImage())
                .optionSummary(order.getOptionSummary())
                .quantity(order.getQuantity())
                .supplyPrice(order.getSupplyPrice())
                .totalPrice(order.getTotalPrice())
                .finalTotalPrice(order.getFinalTotalPrice())
                .salePrice(order.getSalePrice())
                .vat(order.getVat())
                .buyerEmail(order.getBuyerEmail())
                .paymentMethod(order.getPaymentMethod())
                .orderStatus(order.getOrderStatus().name())
                .completedAt(order.getCompletedAt().toLocalDateTime())
                .build();
    }


    // 옵션검증
    private String resolveEstimateProductDisplayName(Estimate estimate) {
        if (estimate == null) {
            return null;
        }
        if (estimate.getProductDisplayName() != null && !estimate.getProductDisplayName().isBlank()) {
            return estimate.getProductDisplayName();
        }
        return estimate.getProductName();
    }

    private String resolveEstimateNation(Estimate estimate) {
        if (estimate == null || estimate.getNation() == null || estimate.getNation().isBlank()) {
            return "KR";
        }
        return estimate.getNation();
    }

    private String resolveOrdermentProductDisplayName(Orderment orderment) {
        if (orderment == null) {
            return null;
        }
        if (orderment.getProductDisplayName() != null && !orderment.getProductDisplayName().isBlank()) {
            return orderment.getProductDisplayName();
        }
        return orderment.getProductName();
    }

    private void validateOptionCombination(Product product, List<Long> optionValueIds, Integer requestedOptionAddPrice) {
        List<ProductOption> productOptions = productOptionRepository.findByProductId(product.getId());

        Set<Long> distinctIds = new HashSet<>(optionValueIds);
        if (distinctIds.size() != optionValueIds.size()) {
            throw new IllegalArgumentException("옵션 값 ID가 중복되었습니다.");
        }

        List<Long> sortedRequestIds = new ArrayList<>(optionValueIds);
        Collections.sort(sortedRequestIds);

        ProductOption matchedOption = productOptions.stream()
                .filter(option -> {
                    List<Long> savedIds = option.getOptionValueIds();
                    if (savedIds == null || savedIds.size() != sortedRequestIds.size()) {
                        return false;
                    }

                    List<Long> sortedSavedIds = new ArrayList<>(savedIds);
                    Collections.sort(sortedSavedIds);
                    return sortedSavedIds.equals(sortedRequestIds);
                })
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("해당 상품의 옵션이 아닙니다."));

        if (!Boolean.TRUE.equals(matchedOption.getIsAvailable())) {
            throw new IllegalArgumentException("비활성화된 옵션은 주문할 수 없습니다.");
        }

        int calculatedOptionAddPrice = matchedOption.getAddPrice() != null ? matchedOption.getAddPrice() : 0;
        int normalizedRequestedOptionAddPrice = requestedOptionAddPrice != null ? requestedOptionAddPrice : 0;

        if (calculatedOptionAddPrice != normalizedRequestedOptionAddPrice) {
            throw new IllegalArgumentException("옵션 추가금액이 올바르지 않습니다.");
        }
    }


    private int sumOptionAddPrice(List<EstimateItem> items) {
        return items.stream()
                .mapToInt(item -> item.getOptionAddPrice() != null ? item.getOptionAddPrice() : 0)
                .sum();
    }


    private String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception e) {
            throw new IllegalArgumentException("JSON 변환 실패", e);
        }
    }


    private String buildOrderOptionSummary(List<EstimateItem> items) {
        return items.stream()
                .map(this::buildItemOptionSummary)
                .filter(summary -> summary != null && !summary.isBlank())
                .collect(Collectors.joining(", "));
    }

    private String buildItemOptionSummary(EstimateItem item) {
        String raw = item.getSnapshotOpValueIds();

        if (raw == null || raw.isBlank()) {
            return "옵션정보 없음";
        }

        try {
            String normalized = raw;

            if (normalized.startsWith("\"") && normalized.endsWith("\"")) {
                normalized = objectMapper.readValue(normalized, String.class);
            }

            List<OrderSelectionRequestDto> selections = parseSelectionSnapshot(normalized, item.getQuantity());

            return selections.stream()
                    .map(this::buildSelectionSummary)
                    .collect(Collectors.joining(", "));
        } catch (Exception e) {
            return "옵션정보 없음";
        }
    }


    private String buildSelectionSummary(OrderSelectionRequestDto selection) {
        List<Long> optionValueIds = selection.getOptionValueIds();
        if (optionValueIds == null || optionValueIds.isEmpty()) {
            return "옵션정보 없음";
        }

        Map<Long, String> optionValueNameMap = optionValueRepository.findAllById(optionValueIds).stream()
                .collect(Collectors.toMap(
                        OptionValue::getId,
                        OptionValue::getValue
                ));

        String optionText = optionValueIds.stream()
                .map(id -> optionValueNameMap.getOrDefault(id, "옵션" + id))
                .collect(Collectors.joining(" / "));

        int quantity = selection.getQuantity() != null ? selection.getQuantity() : 0;

        return optionText + " / 수량 " + quantity + "개";
    }


    // 견적 검증 메서드
    // 해당 견적서가 현재 로그인한 구매자의 견적서인지?
    // 견적서가 승인된 상태인지(주문가능한 상태인지)를 확인
    private void validateEstimate(Estimate estimate, String buyerEmail) {
        // 견적 검증
        if (estimate == null) {
            throw new IllegalArgumentException("존재하지 않는 견적서입니다.");
        }
        Member buyer = memberRepository.findById(estimate.getBuyer().getId())
                .orElseThrow(() -> new IllegalArgumentException("구매자 정보가 올바르지 않습니다."));

        Member seller = memberRepository.findById(estimate.getSeller().getId())
                .orElseThrow(() -> new IllegalArgumentException("판매자 정보가 올바르지 않습니다."));

        Product product = productRepository.findById(estimate.getProduct().getId())
                .orElseThrow(() -> new IllegalArgumentException("상품정보가 존재하지 않습니다."));

        // 구매자 정보 검증
        if (buyer.getEmail() == null || buyer.getName() == null) {
            throw new IllegalArgumentException("구매자 정보가 올바르지 않습니다");
        }
        // 로그인 멤버 검증
        if (!buyer.getEmail().equals(buyerEmail)) {
            throw new IllegalArgumentException("해당 견적에 대한 주문 권한이 없습니다.");
        }
        // 주문 상태 검증
        if (estimate.getEstimateStatus() != EstimateStatus.APPROVED) {
            throw new IllegalArgumentException("해당 견적에 대한 주문 상태가 올바르지 않습니다.");
        }

        // 판매자 검증
        if (seller == null) {
            throw new IllegalArgumentException("판매자 정보가 올바르지 않습니다.");
        }
        // 상품 검증
        if (product == null) {
            throw new IllegalArgumentException("상품정보가 존재하지 않습니다.");
        }
        // 중복 검증
        if (ordermentRepository.existsByEstimateId(estimate.getEstimateId())) {
            throw new IllegalArgumentException("이미 주문이 생성된 견적입니다.");
        }
    }


    public OrderDto findOrderByOrderId(Long orderId) {
        Orderment order = ordermentRepository.findByOrderId(orderId)
                .orElseThrow(() -> new IllegalArgumentException("주문 정보를 찾을 수 없습니다."));

        return toDto(order);
    }

    // 주문상세조회
    public OrderDto findMyOrderDetail(Long orderId, Long buyerId, boolean hasFullRight) {
        Orderment order = ordermentRepository.findByOrderId(orderId)
                .orElseThrow(() -> new IllegalArgumentException("주문 정보를 찾을 수 없습니다."));

        if (!hasFullRight && (order.getBuyerId() == null || !order.getBuyerId().equals(buyerId))) {
            throw new IllegalArgumentException("해당 주문서를 조회할 권한이 없습니다.");
        }

        return toDto(order);
    }


    public Page<OrderDto> findMyOrdersFromBuyer(Long buyerId, OrdermentSearchDto searchDto, int page) {
        Pageable pageable = PageRequest.of(page, 10, Sort.by(Sort.Direction.DESC, "completedAt"));
        return ordermentRepository.searchMyOrders(buyerId, searchDto, pageable)
                .map(this::toOrderDto);
    }


    private OrderDto toOrderDto(Orderment orderment) {
        return OrderDto.builder()
                .orderId(orderment.getOrderId())
                .estimateId(orderment.getEstimateId())
                .productId(orderment.getProductId())
                .productName(resolveOrdermentProductDisplayName(orderment))
                .productDisplayName(resolveOrdermentProductDisplayName(orderment))
                .nation(orderment.getNation())
                .productImage(orderment.getProductImage())
                .quantity(orderment.getQuantity())
                .optionSummary(orderment.getOptionSummary())
                .totalPrice(orderment.getTotalPrice())
                .finalTotalPrice(orderment.getFinalTotalPrice())
                .salePrice(orderment.getSalePrice())
                .buyerEmail(orderment.getBuyerEmail())
                .buyerName(orderment.getBuyerName())
                .paymentMethod(orderment.getPaymentMethod())
                .orderStatus(orderment.getOrderStatus() != null ? orderment.getOrderStatus().name() : null)
                .completedAt(orderment.getCompletedAt() != null ? orderment.getCompletedAt().toLocalDateTime() : null)
                .build();
    }

    // 히스토리 저장
    @Transactional
    public void saveOrderHistory(Long orderId,
                                 OrderStatus orderStatus,
                                 Long changedBy,
                                 String changedByRole,
                                 String changeReason) {
        ordermentHistoryRepository.save(OrdermentHistory.builder()
                .orderId(orderId)
                .orderStatus(orderStatus)
                .changedBy(changedBy)
                .changedByRole(changedByRole)
                .changeReason(changeReason)
                .createdAt(LocalDateTime.now())
                .build());
    }

    // 다중 배송
    private void validateDeliveries(List<OrderDeliveryRequestDto> deliveries,
                                    Estimate estimate,
                                    List<EstimateItem> estimateItems) {
        boolean multiDeliveryEnabled = estimateItems.stream()
                .anyMatch(EstimateItem::isMultideliveryOptionEnabled);

        if (deliveries == null || deliveries.isEmpty()) {
            throw new IllegalArgumentException("배송지 정보가 없습니다.");
        }

        if (!multiDeliveryEnabled && deliveries.size() != 1) {
            throw new IllegalArgumentException("단일 배송 주문은 배송지 1개만 입력할 수 있습니다.");
        }

        if (multiDeliveryEnabled && deliveries.size() > 3) {
            throw new IllegalArgumentException("다중 배송은 최대 3개의 배송지만 입력할 수 있습니다.");
        }

        Map<String, Integer> expectedQtyMap = buildExpectedQuantityMap(estimateItems);
        Map<String, Integer> distributedQtyMap = new HashMap<>();

        for (int i = 0; i < deliveries.size(); i++) {
            OrderDeliveryRequestDto delivery = deliveries.get(i);
            validateDeliveryAddress(delivery, i + 1);
            validateDeliveryItems(delivery, i + 1, expectedQtyMap, distributedQtyMap);
        }

        for (Map.Entry<String, Integer> entry : expectedQtyMap.entrySet()) {
            int actual = distributedQtyMap.getOrDefault(entry.getKey(), 0);
            if (actual != entry.getValue()) {
                throw new IllegalArgumentException("옵션별 분배 수량 합계가 견적 수량과 일치하지 않습니다.");
            }
        }
    }

    private void validateDeliveryAddress(OrderDeliveryRequestDto delivery, int index) {
        if (delivery == null) {
            throw new IllegalArgumentException(index + "번 배송지 정보가 없습니다.");
        }

        if (isBlank(delivery.getReceiverName())) {
            throw new IllegalArgumentException(index + "번 배송지 수령인명이 없습니다.");
        }

        if (isBlank(delivery.getReceiverPhone())) {
            throw new IllegalArgumentException(index + "번 배송지 연락처가 없습니다.");
        }

        if (isBlank(delivery.getReceiverZip())) {
            throw new IllegalArgumentException(index + "번 배송지 우편번호가 없습니다.");
        }

        if (isBlank(delivery.getReceiverAddress())) {
            throw new IllegalArgumentException(index + "번 배송지 주소가 없습니다.");
        }

        if (isBlank(delivery.getReceiverDetailAddress())) {
            throw new IllegalArgumentException(index + "번 배송지 상세주소가 없습니다.");
        }
    }

    private void validateDeliveryItems(OrderDeliveryRequestDto delivery,
                                       int deliveryIndex,
                                       Map<String, Integer> expectedQtyMap,
                                       Map<String, Integer> distributedQtyMap) {
        if (delivery.getItems() == null || delivery.getItems().isEmpty()) {
            throw new IllegalArgumentException(deliveryIndex + "번 배송지에 배분된 상품이 없습니다.");
        }

        for (OrderDeliveryItemRequestDto item : delivery.getItems()) {
            if (item.getEstimateItemId() == null) {
                throw new IllegalArgumentException(deliveryIndex + "번 배송지에 견적 항목 정보가 없습니다.");
            }

            if (item.getQuantity() == null || item.getQuantity() < 1) {
                throw new IllegalArgumentException(deliveryIndex + "번 배송지 상품 수량은 1개 이상이어야 합니다.");
            }

            String key = buildDeliveryItemKey(item.getEstimateItemId(), item.getOptionValueIds());

            if (!expectedQtyMap.containsKey(key)) {
                throw new IllegalArgumentException("견적에 없는 옵션 조합이 배송지에 포함되어 있습니다.");
            }

            int nextQty = distributedQtyMap.getOrDefault(key, 0) + item.getQuantity();
            int maxQty = expectedQtyMap.get(key);

            if (nextQty > maxQty) {
                throw new IllegalArgumentException("배송지별 분배 수량이 견적 수량을 초과했습니다.");
            }

            distributedQtyMap.put(key, nextQty);
        }
    }

    private Map<String, Integer> buildExpectedQuantityMap(List<EstimateItem> estimateItems) {
        Map<String, Integer> result = new HashMap<>();

        for (EstimateItem item : estimateItems) {
            List<OrderSelectionRequestDto> selections = parseEstimateSelections(item);

            if (selections.isEmpty()) {
                String key = buildDeliveryItemKey(item.getId(), List.of());
                result.put(key, item.getQuantity());
                continue;
            }

            for (OrderSelectionRequestDto selection : selections) {
                String key = buildDeliveryItemKey(item.getId(), selection.getOptionValueIds());
                result.put(key, selection.getQuantity());
            }
        }

        return result;
    }

    private List<OrderSelectionRequestDto> parseEstimateSelections(EstimateItem item) {
        try {
            String raw = item.getSnapshotOpValueIds();

            if (raw == null || raw.isBlank() || "[]".equals(raw.trim())) {
                return List.of();
            }

            String normalized = raw;
            if (normalized.startsWith("\"") && normalized.endsWith("\"")) {
                normalized = objectMapper.readValue(normalized, String.class);
            }

            return parseSelectionSnapshot(normalized, item.getQuantity());
        } catch (Exception e) {
            throw new IllegalArgumentException("견적 옵션 정보를 해석할 수 없습니다.");
        }
    }

    private List<OrderSelectionRequestDto> parseSelectionSnapshot(String normalized, Integer quantity) throws Exception {
        JsonNode node = objectMapper.readTree(normalized);
        JsonNode arr = node.isTextual() ? objectMapper.readTree(node.asText()) : node;

        if (arr.isArray() && !arr.isEmpty() && arr.get(0).isNumber()) {
            List<Long> optionValueIds = new ArrayList<>();
            for (JsonNode idNode : arr) {
                optionValueIds.add(idNode.asLong());
            }

            return List.of(OrderSelectionRequestDto.builder()
                    .optionValueIds(optionValueIds)
                    .quantity(quantity)
                    .build());
        }

        return Arrays.asList(objectMapper.readValue(normalized, OrderSelectionRequestDto[].class));
    }

    private String buildDeliveryItemKey(Long estimateItemId, List<Long> optionValueIds) {
        List<Long> normalized = optionValueIds == null ? new ArrayList<>() : new ArrayList<>(optionValueIds);
        Collections.sort(normalized);
        return estimateItemId + ":" + normalized.stream()
                .map(String::valueOf)
                .collect(Collectors.joining(","));
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }


    // 환불 상태 기준 주문 상태 변화
    private void syncRefundStatus(RefundStatus refundStatus, OrderStatus orderStatus, String reason) {
        List<Long> orderIds = refundRepository.findOrdermentIdsByRefundStatus(refundStatus);

        for (Long orderId : orderIds) {
            Orderment orderment = ordermentRepository.findByOrderId(orderId)
                    .orElseThrow(() -> new IllegalArgumentException("주문 정보를 찾을 수 없습니다."));

            // 이미 목표 주문 상태면 이력을 남기지 않고 건너뜀(방어 코드)
            if (orderment.getOrderStatus() == orderStatus) {
                continue;
            }

            ordermentHistoryService.changeOrderStatus(
                    orderId,
                    orderStatus,
                    null,
                    "SYSTEM",
                    reason
            );
        }
    }


    // 주문 상태 변경 메서드
    @Transactional
    public void changeOrderStatus(){
        // 모든 배송지가 배송완료면
        syncCommonDeliveryStatus(
                DeliveryStatus.DELIVERED,
                OrderStatus.ORDER_DELIVERY_COMPLETE,
                "모든 배송지가 배송 완료되어 주문 상태 자동 변경"
        );

        // 모든 배송지가 배송중이면
        syncCommonDeliveryStatus(
                DeliveryStatus.ACCEPTED,
                OrderStatus.ORDER_DELIVERY,
                "모든 배송지가 배송 중으로 변경되어 주문 상태 자동 변경"
        );

        // 환불 완료 건이 하나라도 있으면 주문 상태를 환불로 변경
        syncRefundStatus(
                RefundStatus.APPROVED,
                OrderStatus.ORDER_REFUND,
                "환불 완료 건이 존재하여 주문 상태 자동 변경"
        );

        // 반품 반려 건이 하나라도 있으면 주문 상태를 반품 반려로 변경
        syncRefundStatus(
                RefundStatus.REJECTED,
                OrderStatus.ORDER_REFUND_CANCEL,
                "반품 반려 건이 존재하여 주문 상태 자동 변경"
        );

    }

    // 배송 상태 기준 주문 상태 변화
    private void syncCommonDeliveryStatus(DeliveryStatus deliveryStatus, OrderStatus orderStatus, String reason) {
        List<Long> orderid = deliveryRepository.findOrdermentIdsByCommonDeliveryStatus(deliveryStatus);

        for(Long orderId : orderid){
            Orderment orderment = ordermentRepository.findByOrderId(orderId)
                    .orElseThrow(() -> new IllegalArgumentException("주문 정보를 찾을 수 없습니다."));


            // 이미 환불 또는 반품 반려 상태인 주문은 배송 상태 기준으로 다시 덮어쓰면 안 됨
            // ex) ORDER_REFUND 상태인데 배송지가 DELIVERED라서 ORDER_DELIVERY_COMPLETE로 돌아가는 문제 방지
            if (orderment.getOrderStatus() == OrderStatus.ORDER_REFUND
                    || orderment.getOrderStatus() == OrderStatus.ORDER_REFUND_CANCEL) {
                continue;
            }

            // 이미 목표 주문 상태면 다시 이력 남기지 않고 건너뜀
            if (orderment.getOrderStatus() == orderStatus) {
                continue;
            }

            ordermentHistoryService.changeOrderStatus(
                    orderId,
                    orderStatus,
                    null,
                    "SYSTEM",
                    reason
            );
        }
    }

    // 부모,자식계정의 제품을 참조하는 주문서 조회(배송중, 주문완료)
    @Transactional
    public List<Orderment> findTargetOrdersByParentSeller(Long parentMemberId){
        List<Long> sellerIds = resolveParentAndChildMemberIds(parentMemberId);

        if(sellerIds.isEmpty()){
            return List.of();
        }

        List<OrderStatus> statuses = List.of(OrderStatus.ORDER_APPROVED, OrderStatus.ORDER_DELIVERY);

        return ordermentRepository.findOrdersByProductOwnerIdsAndStatuses(sellerIds, statuses);
    }

    // 부모, 자식이 구매중인 주문 조회
    @Transactional
    public List<Orderment> findAllPurchaseItems(Long parentMemberId){
        List<Long> sellerIds = resolveParentAndChildMemberIds(parentMemberId);

        if(sellerIds.isEmpty()){
            return List.of();
        }

        List<OrderStatus> statuses = List.of(OrderStatus.ORDER_APPROVED, OrderStatus.ORDER_DELIVERY);

        return ordermentRepository.findAllPurchaseItems(sellerIds, statuses);
    }

//    부모 + 자식 Id 구하는 메서드
    private List<Long> resolveParentAndChildMemberIds(Long parentMemberId) {
        Member parent = memberRepository.findById(parentMemberId).orElseThrow(() -> new IllegalArgumentException("부모 회원 정보를 찾을 수 없습니다."));

        List<Long> memberIds = new ArrayList<>();
        memberIds.add(parent.getId());

        memberRepository.findByParentsEmail(parent.getEmail()).forEach(child -> memberIds.add(child.getId()));

        return memberIds;
    }


}
