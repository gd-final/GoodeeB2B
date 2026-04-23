package com.goodee.b2b.settlement.controller;

import com.goodee.b2b.member.Member;
import com.goodee.b2b.member.MemberRepository;
import com.goodee.b2b.member.MemberResponseDto;
import com.goodee.b2b.member.MemberService;
import com.goodee.b2b.security.CustomUserDetails;
import com.goodee.b2b.settlement.dto.*;
import com.goodee.b2b.settlement.service.SettlementDisputeService;
import com.goodee.b2b.settlement.service.SettlementService;
import com.goodee.b2b.utils.ApiResponseDto;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/admin/settlement")
@RequiredArgsConstructor
public class AdminSettlementController {

    private final SettlementService settlementService;
    private final MemberRepository memberRepository;
    private final MemberService memberService;
    private final SettlementDisputeService disputeService;

    @ModelAttribute
    public void addMember(@AuthenticationPrincipal CustomUserDetails user, Model model) {
        if (user == null) return;
        Member member = memberRepository.findByEmail(user.getUsername()).orElse(null);
        if (member == null) return;

        Set<String> auth = user.getAuthorities().stream()
                .map(a -> a.getAuthority())
                .collect(Collectors.toSet());

        MemberResponseDto dto = memberService.mappingFromMember(member);
        dto.setSeller(auth.contains("SELLER") || auth.contains("FULL_RIGHT"));
        dto.setBuyer(auth.contains("BUYER") || auth.contains("FULL_RIGHT"));
        dto.setAdmin(auth.contains("ADMIN"));
        model.addAttribute("member", dto);
    }

    @GetMapping
    public String settlementList(@ModelAttribute SettlementSearchDto searchDto, Model model) {
        Page<AdminSettlementListDto> page = settlementService.getSettlementsForAdmin(searchDto);
        model.addAttribute("page", page);
        model.addAttribute("searchDto", searchDto);
        model.addAttribute("statusCounts", settlementService.getStatusCountsForAdmin());
        return "admin/settlement/settlement-list";
    }

    @GetMapping("/list")
    @ResponseBody
    public ResponseEntity<ApiResponseDto> settlementListApi(@ModelAttribute SettlementSearchDto searchDto) {
        Page<AdminSettlementListDto> page = settlementService.getSettlementsForAdmin(searchDto);
        return ResponseEntity.ok(ApiResponseDto.builder()
                .success(true)
                .message("정산 목록 조회 성공")
                .data(page)
                .build());
    }

    @GetMapping("/{parentSellerId}")
    public String settlementDetail(@PathVariable Long parentSellerId,
                                   @RequestParam String yearMonth,
                                   Model model) {
        AdminSettlementDetailDto detail = settlementService.getAdminSettlementDetail(parentSellerId, yearMonth);
        model.addAttribute("detail", detail);
        model.addAttribute("yearMonth", yearMonth);
        model.addAttribute("parentSellerId", parentSellerId);
        return "admin/settlement/settlement-detail";
    }

    @GetMapping("/{parentSellerId}/items")
    @ResponseBody
    public ResponseEntity<ApiResponseDto> settlementItems(
            @PathVariable Long parentSellerId,
            @RequestParam String yearMonth,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) Long sellerId,
            @RequestParam(required = false) String productName,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate confirmedFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate confirmedTo,
            @RequestParam(required = false) Boolean refunded) {

        LocalDateTime from = confirmedFrom != null ? confirmedFrom.atStartOfDay() : null;
        LocalDateTime to   = confirmedTo   != null ? confirmedTo.atTime(23, 59, 59) : null;

        Page<SettlementItemDto> items = settlementService.getAdminSettlementItems(
                parentSellerId, yearMonth, sellerId, productName, from, to, refunded, page, size);

        return ResponseEntity.ok(ApiResponseDto.builder()
                .success(true)
                .message("주문 내역 조회 성공")
                .data(items)
                .build());
    }


    @GetMapping("/api/dispute/{settlementId}")
    @ResponseBody
    public ResponseEntity<ApiResponseDto> getLatestDispute(@PathVariable Long settlementId) {
        List<SettlementDisputeDto> disputes = disputeService.getDisputes(settlementId);
        return ResponseEntity.ok(ApiResponseDto.builder()
                .success(true)
                .message("이의신청 조회 성공")
                .data(disputes)
                .build());
    }

    @PatchMapping("/api/dispute/{disputeId}/review")
    @ResponseBody
    public ResponseEntity<ApiResponseDto> reviewDispute(@PathVariable Long disputeId) {
        try {
            disputeService.reviewDispute(disputeId);
            return ResponseEntity.ok(ApiResponseDto.builder()
                    .success(true).message("검토 시작으로 변경되었습니다.").build());
        } catch (IllegalStateException e) {
            return ResponseEntity.badRequest().body(ApiResponseDto.builder()
                    .success(false).message(e.getMessage()).build());
        }
    }

    @PatchMapping("/api/dispute/approve")
    @ResponseBody
    public ResponseEntity<ApiResponseDto> approveDispute(@RequestBody DisputeApproveRequestDto req) {
        try {
            disputeService.approveDispute(req);
            return ResponseEntity.ok(ApiResponseDto.builder()
                    .success(true).message("이의신청이 승인되었습니다.").build());
        } catch (IllegalStateException e) {
            return ResponseEntity.badRequest().body(ApiResponseDto.builder()
                    .success(false).message(e.getMessage()).build());
        }
    }

    @PatchMapping("/api/dispute/reject")
    @ResponseBody
    public ResponseEntity<ApiResponseDto> rejectDispute(@RequestBody DisputeRejectRequestDto req) {
        try {
            disputeService.rejectDispute(req);
            return ResponseEntity.ok(ApiResponseDto.builder()
                    .success(true).message("이의신청이 거절되었습니다.").build());
        } catch (IllegalStateException e) {
            return ResponseEntity.badRequest().body(ApiResponseDto.builder()
                    .success(false).message(e.getMessage()).build());
        }
    }

    @GetMapping("/api/{parentSellerId}/disputes")
    @ResponseBody
    public ResponseEntity<ApiResponseDto> getDisputes(
            @PathVariable Long parentSellerId,
            @RequestParam String yearMonth) {
        AdminSettlementDetailDto detail = settlementService.getAdminSettlementDetail(parentSellerId, yearMonth);
        List<SettlementDisputeDto> disputes = detail.getSubList().stream()
                .flatMap(sub -> disputeService.getDisputes(sub.getSettlementId()).stream())
                .toList();
        return ResponseEntity.ok(ApiResponseDto.builder()
                .success(true)
                .message("이의신청 목록 조회 성공")
                .data(disputes)
                .build());
    }
}