package com.goodee.b2b.delivery.controller;

import com.goodee.b2b.delivery.dto.DeliverySearchDto;
import com.goodee.b2b.delivery.dto.DeliveryStatusDto;
import com.goodee.b2b.delivery.service.DeliveryService;
import com.goodee.b2b.delivery.service.RefundService;
import com.goodee.b2b.member.Member;
import com.goodee.b2b.member.MemberRepository;
import com.goodee.b2b.member.MemberResponseDto;
import com.goodee.b2b.member.MemberService;
import com.goodee.b2b.security.CustomUserDetails;
import com.goodee.b2b.security.DeliveryAccessValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Set;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/mypage/delivery")
@RequiredArgsConstructor
@Slf4j
public class DeliveryController {

    private final DeliveryService deliveryService;
    private final MemberService memberService;
    private final RefundService refundService;
    private final DeliveryAccessValidator deliveryAccessValidator;
    private final MemberRepository memberRepository;

    @ModelAttribute
    public void addMember(@AuthenticationPrincipal CustomUserDetails user, Model model) {
        if (user == null) return;
        memberRepository.findByEmail(user.getUsername()).ifPresent(m -> {
            Set<String> auth = user.getAuthorities().stream()
                    .map(a -> a.getAuthority())
                    .collect(Collectors.toSet());
            MemberResponseDto dto = memberService.mappingFromMember(m);
            dto.setSeller(auth.contains("SELLER") || auth.contains("FULL_RIGHT"));
            dto.setBuyer(auth.contains("BUYER") || auth.contains("FULL_RIGHT"));
            dto.setAdmin(auth.contains("ADMIN"));
            model.addAttribute("member", dto);
        });
    }

    @GetMapping
    public String deliveryList(@AuthenticationPrincipal CustomUserDetails user,
                               DeliverySearchDto searchDto,
                               Pageable pageable,
                               Model model) {
        searchDto.setRole("BUY");
        model.addAttribute("searchDto", searchDto);
        model.addAttribute("page", deliveryService.getDeliveryList(user, searchDto, pageable));
        model.addAttribute("statusCounts", deliveryService.getStatusCounts(user, "BUY"));


        return "mypage/delivery/list";
    }

    @GetMapping("/detail")
    public String deliveryDetail(@AuthenticationPrincipal CustomUserDetails user,
                                 @RequestParam Long deliveryId,
                                 Model model) {

        DeliveryStatusDto delivery = deliveryService.getDeliveryStatus(deliveryId);
        deliveryAccessValidator.validateBuyerAccess(user, delivery.getOrdermentId());

        model.addAttribute("refunds", refundService.getRefundsByDeliveryId(deliveryId));
        model.addAttribute("delivery", delivery);

        return "mypage/delivery/detail";
    }
}