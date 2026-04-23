package com.goodee.b2b.orderment;

import com.goodee.b2b.delivery.dto.DeliveryListDto;
import com.goodee.b2b.delivery.service.DeliveryService;
import com.goodee.b2b.estimate.Estimate;
import com.goodee.b2b.estimate.EstimateDto;
import com.goodee.b2b.estimate.EstimateService;
import com.goodee.b2b.orderment.payment.Payment;
import com.goodee.b2b.orderment.payment.PaymentMethod;
import com.goodee.b2b.orderment.payment.PaymentRepository;
import com.goodee.b2b.orderment.payment.PaymentStatus;
import com.goodee.b2b.portOne.PaymentCompleteRequest;
import com.goodee.b2b.portOne.PortOnePayment;
import com.goodee.b2b.portOne.PortOneService;
import com.goodee.b2b.security.CustomUserDetails;
import com.goodee.b2b.utils.exception.exs.AccessDeniedException;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Controller
@RequiredArgsConstructor
public class OrderController {
    private final OrdermentService ordermentService;
    private final PortOneService portOneService;
    private final OrdermentRepository ordermentRepository;
    private final PaymentRepository paymentRepository;
    private final EstimateService estimateService;
    private final DeliveryService deliveryService;

    @Value("${portOne.api.StoreId}")
    private String portOneStoreId;

    @Value("${portOne.payment.channel.key}")
    private String portOneChannelKey;
    // 주문내역 조회(구매자)
    @GetMapping("/mypage/order/myOrders")
    public String buyerOrders(@AuthenticationPrincipal CustomUserDetails user,
                              @ModelAttribute OrdermentSearchDto searchDto,
                              @RequestParam(defaultValue = "0") int page,
                              Model model) {
        boolean canView = user.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("BUYER")
                        || a.getAuthority().equals("FULL_RIGHT"));

        if (!canView) {
            throw new AccessDeniedException("구매자권한이 있는 유저만이 접근가능합니다.");
        }

        Page<OrderDto> orderPage = ordermentService.findMyOrdersFromBuyer(user.getMemberId(), searchDto, page);
        Map<Long, List<DeliveryListDto>> deliveryMap = orderPage.getContent().stream()
                .collect(Collectors.toMap(
                        OrderDto::getOrderId,
                        order -> deliveryService.getDeliveryListByOrdermentId(order.getOrderId())
                ));

        model.addAttribute("page", orderPage);
        model.addAttribute("orders", orderPage.getContent());
        model.addAttribute("currentPage", page);
        model.addAttribute("searchDto", searchDto);
        model.addAttribute("totalCount", orderPage.getTotalElements());
        model.addAttribute("deliveryMap", deliveryMap);
        return "mypage/orderment/buyerOrdermentList";
    }

    @GetMapping("/mypage/order/myOrder/{orderId}")
    public String buyerOrderDetail(@PathVariable Long orderId,
                                   @AuthenticationPrincipal CustomUserDetails user,
                                   Model model) {
        boolean canView = user.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("BUYER")
                        || a.getAuthority().equals("FULL_RIGHT"));

        if (!canView) {
            throw new AccessDeniedException("구매자권한이 있는 유저만이 접근가능합니다.");
        }

        boolean hasFullRight = user.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("FULL_RIGHT"));

        model.addAttribute("order", ordermentService.findMyOrderDetail(orderId, user.getMemberId(), hasFullRight));
        model.addAttribute("payment", paymentRepository.findByOrderId(orderId).orElse(null));
        model.addAttribute("deliveries", deliveryService.getDeliveryListByOrdermentId(orderId));

        return "mypage/orderment/buyerOrdermentList_detail";
    }

    @GetMapping("/order/myOrders/{orderId}/statement")
    public String buyerOrderStatement(@PathVariable Long orderId,
                                      @AuthenticationPrincipal CustomUserDetails user,
                                      Model model) {
        boolean canView = user.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("BUYER")
                        || a.getAuthority().equals("FULL_RIGHT"));

        if (!canView) {
            throw new AccessDeniedException("구매자권한이 있는 유저만이 접근가능합니다.");
        }

        boolean hasFullRight = user.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("FULL_RIGHT"));

        model.addAttribute("order", ordermentService.findMyOrderDetail(orderId, user.getMemberId(), hasFullRight));
        model.addAttribute("payment", paymentRepository.findByOrderId(orderId).orElse(null));
        model.addAttribute("deliveries", deliveryService.getDeliveryListByOrdermentId(orderId));


        return "mypage/orderment/buyerOrdermentList_statement";
    }

    // 주문/결제 페이지 이동
    // 결제 페이지 렌더링
    @GetMapping({"/order/{estimatedId}", "/order/estimate/{estimatedId}"})
    public String orderDetail(@PathVariable Long estimatedId,
                              @AuthenticationPrincipal CustomUserDetails user,
                              Model model) {
        // 주문 가능 견적인지 검증
        Estimate estimate = estimateService.validateEstimateForOrder(estimatedId, user.getMemberId());
        EstimateDto estimateDetail = estimateService.findMyEstimateDetail(estimatedId, user.getUsername());
        model.addAttribute("estimate", estimate);
        model.addAttribute("estimateItems", estimateDetail.getItems());
        model.addAttribute("multiDelivery", Boolean.TRUE.equals(estimateDetail.getMultiDelivery()));
        model.addAttribute("portOneStoreId", portOneStoreId);
        model.addAttribute("portOneChannelKey", portOneChannelKey);
        model.addAttribute("buyerEmail", user.getUsername());
        return "/orderment/order";
    }

    @GetMapping("/order/complete/{orderId}")
    public String orderComplete(@PathVariable Long orderId, Model model) {
        boolean isPaid = paymentRepository.existsByOrderIdAndPaymentStatus(orderId, PaymentStatus.COMPLETED);

        if (!isPaid) {
            return "redirect:/";
        }

        model.addAttribute("order", ordermentService.findOrderByOrderId(orderId));

        return "/orderment/order_complete";
    }

    // 결제 성공
    @PostMapping("/api/order/payment/complete")
    public ResponseEntity<?> complete(@RequestBody PaymentCompleteRequest req,
                                      @AuthenticationPrincipal CustomUserDetails user) {

            PortOnePayment portOnePayment = null;

            // 직접입금이 아닌 경우에만 PG 결제 조회
            if (!"VIRTUAL_ACCOUNT".equals(req.getPaymentMethod())) {
                portOnePayment = portOneService.getPayment(req.getPaymentId());

                if (portOnePayment == null) {
                    return ResponseEntity.badRequest().body("포트원 결제 조회 실패");
                }

                if (!"PAID".equals(portOnePayment.getStatus())) {
                    return ResponseEntity.badRequest().body("결제 완료 상태가 아닙니다.");
                }

                if (portOnePayment.getAmount() == null || !portOnePayment.getAmount().equals(req.getAmount())) {
                    return ResponseEntity.badRequest().body("결제 금액 불일치");
                }
            }

            OrderDto order = ordermentService.createOrderFromEstimate(
                    req.getEstimateId(),
                    user.getUsername(),
                    req
            );


            PaymentMethod paymentMethod = PaymentMethod.valueOf(req.getPaymentMethod());

            PaymentStatus paymentStatus;
            LocalDateTime approvedAt = null;
            LocalDateTime depositedAt = null;

            if (paymentMethod == PaymentMethod.VIRTUAL_ACCOUNT) {
                paymentStatus = PaymentStatus.WAITING_DEPOSIT;
            } else {
                paymentStatus = PaymentStatus.COMPLETED;
                approvedAt = portOnePayment != null && portOnePayment.getApprovedAt() != null
                        ? portOnePayment.getApprovedAt()
                        : LocalDateTime.now();
            }



            Payment savedPayment = Payment.builder()
                    .orderId(order.getOrderId())
                    .paymentMethod(paymentMethod)
                    .paymentStatus(paymentStatus)
                    .paidAmount(req.getAmount())
                    .supplyPrice(order.getSupplyPrice())
                    .vat(order.getVat())
                    .salePrice(order.getSalePrice())
                    .currency(req.getCurrency() != null ? req.getCurrency() : "KRW")
                    .approvedAt(approvedAt)
                    .gatewayProvider(
                            req.getGatewayProvider() != null
                                    ? req.getGatewayProvider()
                                    : (portOnePayment != null ? portOnePayment.getPgProvider() : null)
                    )
                    .gatewayTransactionId(req.getGatewayTransactionId())
                    .gatewayPaymentId(
                            portOnePayment != null
                                    ? portOnePayment.getPaymentId()
                                    : req.getPaymentId()
                    )
                    .cancelTotalAmount(0)
                    .cancelPartialAmount(0)
                    .virtualAccountBankName(req.getVirtualAccountBankName())
                    .virtualAccountNumber(req.getVirtualAccountNumber())
                    .virtualAccountHolder(req.getVirtualAccountHolder())
                    .depositorName(req.getDepositorName())
                    .depositDueAt(req.getDepositDueAt())
                    .depositedAt(depositedAt)
                    .paymentConfirmedBy(null)
                    .paymentMemo(null)
                    .createdAt(LocalDateTime.now())
                    .build();

            paymentRepository.save(savedPayment);

            if (paymentStatus == PaymentStatus.COMPLETED) {
                ordermentService.notifySellerPaymentCompleted(order.getOrderId());
            }

            return ResponseEntity.ok("/order/complete/" + order.getOrderId());
    }

    @GetMapping("/quote/{estimateId}/order-available")
    public ResponseEntity<Boolean> isOrderAvailable(@PathVariable Long estimateId,
                                                    @AuthenticationPrincipal CustomUserDetails user) {
        return ResponseEntity.ok(estimateService.isOrderAvailable(estimateId, user.getMemberId()));
    }



}
