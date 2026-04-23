package com.goodee.b2b.settlement.controller;

import com.goodee.b2b.member.Member;
import com.goodee.b2b.member.MemberRepository;
import com.goodee.b2b.member.MemberResponseDto;
import com.goodee.b2b.member.MemberService;
import com.goodee.b2b.security.CustomUserDetails;
import com.goodee.b2b.settlement.dto.*;
import com.goodee.b2b.settlement.enums.DisputeStatus;
import com.goodee.b2b.settlement.enums.SettlementStatus;
import com.goodee.b2b.settlement.service.SettlementDisputeService;
import com.goodee.b2b.settlement.service.SettlementPermissionService;
import com.goodee.b2b.settlement.service.SettlementService;
import com.goodee.b2b.utils.ApiResponseDto;
import jakarta.persistence.EntityNotFoundException;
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
@RequestMapping("/mypage/settlement")
@RequiredArgsConstructor
public class SellerSettlementController {

    private final SettlementService settlementService;
    private final MemberRepository memberRepository;
    private final MemberService memberService;
    private final SettlementDisputeService disputeService;
    private final SettlementPermissionService permissionService;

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

    private Member getMember(Long memberId) {
        return memberRepository.findById(memberId)
                .orElseThrow(() -> new EntityNotFoundException("회원을 찾을 수 없습니다."));
    }

    // 목록
    @GetMapping
    public String settlementList(@ModelAttribute SettlementSearchDto searchDto,
                                 @AuthenticationPrincipal CustomUserDetails userDetails,
                                 Model model) {
        Long memberId = userDetails.getMemberId();

        if (permissionService.isParentAccount(memberId)) {
            Page<AdminSettlementListDto> page = settlementService.getSettlementsForParent(searchDto, memberId);
            model.addAttribute("page", page);
            model.addAttribute("searchDto", searchDto);
            model.addAttribute("statusCounts", settlementService.getStatusCountsForParent(memberId));
            return "mypage/settlement/settlement-list-parent";
        } else {
            Page<SettlementListDto> page = settlementService.getSettlements(searchDto, memberId);
            model.addAttribute("page", page);
            model.addAttribute("searchDto", searchDto);
            model.addAttribute("statusCounts", settlementService.getStatusCounts(memberId));
            return "mypage/settlement/settlement-list";
        }
    }

    @GetMapping("/list")
    @ResponseBody
    public ResponseEntity<ApiResponseDto> settlementListApi(@ModelAttribute SettlementSearchDto searchDto,
                                                            @AuthenticationPrincipal CustomUserDetails userDetails) {
        Long memberId = userDetails.getMemberId();

        if (permissionService.isParentAccount(memberId)) {
            Page<AdminSettlementListDto> page = settlementService.getSettlementsForParent(searchDto, memberId);
            return ResponseEntity.ok(ApiResponseDto.builder()
                    .success(true).message("정산 목록 조회 성공").data(page).build());
        } else {
            Page<SettlementListDto> page = settlementService.getSettlements(searchDto, memberId);
            return ResponseEntity.ok(ApiResponseDto.builder()
                    .success(true).message("정산 목록 조회 성공").data(page).build());
        }
    }

    // 상세
    @GetMapping("/{id}")
    public String settlementDetail(@PathVariable Long id,
                                   @RequestParam(required = false) String yearMonth,
                                   @AuthenticationPrincipal CustomUserDetails userDetails,
                                   Model model) {
        Long memberId = userDetails.getMemberId();

        if (permissionService.isParentAccount(memberId)) {
            AdminSettlementDetailDto detail = settlementService.getParentSettlementDetail(memberId, yearMonth);
            model.addAttribute("detail", detail);
            model.addAttribute("yearMonth", yearMonth);
            model.addAttribute("parentSellerId", memberId);

            // 배너용 플래그
            List<AdminSettlementSubDto> subList = detail.getSubList();
            model.addAttribute("allPending", subList.stream()
                    .allMatch(s -> s.getSettlementStatus() == SettlementStatus.PENDING));
            model.addAttribute("hasProcessing", subList.stream()
                    .anyMatch(s -> s.getSettlementStatus() == SettlementStatus.PROCESSING));
            model.addAttribute("hasRequested", subList.stream()
                    .anyMatch(s -> s.getLatestDisputeStatus() == DisputeStatus.REQUESTED));
            model.addAttribute("hasReviewing", subList.stream()
                    .anyMatch(s -> s.getLatestDisputeStatus() == DisputeStatus.REVIEWING));
            model.addAttribute("hasApplied", subList.stream()
                    .anyMatch(s -> s.getLatestDisputeStatus() == DisputeStatus.APPLIED));
            model.addAttribute("hasRejected", subList.stream()
                    .anyMatch(s -> s.getLatestDisputeStatus() == DisputeStatus.REJECTED));


            return "mypage/settlement/settlement-detail-parent";
        } else {
            SettlementDetailDto detail = settlementService.getSettlementDetail(id, memberId);
            model.addAttribute("detail", detail);
            return "mypage/settlement/settlement-detail";
        }
    }

    /* ══════════════════════════════════════════
       주문 내역
       ══════════════════════════════════════════ */
    @GetMapping("/{settlementId}/items")
    @ResponseBody
    public ResponseEntity<ApiResponseDto> settlementItems(
            @PathVariable Long settlementId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String productName,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate confirmedFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate confirmedTo,
            @RequestParam(required = false) Boolean refunded,
            @AuthenticationPrincipal CustomUserDetails userDetails) {

        LocalDateTime from = confirmedFrom != null ? confirmedFrom.atStartOfDay() : null;
        LocalDateTime to   = confirmedTo   != null ? confirmedTo.atTime(23, 59, 59) : null;

        Page<SettlementItemDto> items = settlementService.getSettlementItems(
                settlementId, userDetails.getMemberId(),
                productName, from, to, refunded, page, size);

        return ResponseEntity.ok(ApiResponseDto.builder()
                .success(true).message("주문 내역 조회 성공").data(items).build());
    }

    @GetMapping("/parent/items")
    @ResponseBody
    public ResponseEntity<ApiResponseDto> parentSettlementItems(
            @RequestParam String yearMonth,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) Long sellerId,
            @RequestParam(required = false) String productName,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate confirmedFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate confirmedTo,
            @RequestParam(required = false) Boolean refunded,
            @AuthenticationPrincipal CustomUserDetails userDetails) {

        Long memberId = userDetails.getMemberId();

        if (permissionService.isChildAccount(memberId)) {
            return ResponseEntity.status(403).body(ApiResponseDto.builder()
                    .success(false).message("접근 권한이 없습니다.").build());
        }

        LocalDateTime from = confirmedFrom != null ? confirmedFrom.atStartOfDay() : null;
        LocalDateTime to   = confirmedTo   != null ? confirmedTo.atTime(23, 59, 59) : null;

        Page<SettlementItemDto> items = settlementService.getAdminSettlementItems(
                memberId, yearMonth, sellerId, productName, from, to, refunded, page, size);

        return ResponseEntity.ok(ApiResponseDto.builder()
                .success(true).message("주문 내역 조회 성공").data(items).build());
    }

    /* ══════════════════════════════════════════
       이의신청
       ══════════════════════════════════════════ */
    @PostMapping("/{settlementId}/dispute")
    @ResponseBody
    public ResponseEntity<ApiResponseDto> createDispute(
            @PathVariable Long settlementId,
            @RequestParam String reason,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        try {
            disputeService.createDispute(settlementId, userDetails.getMemberId(), reason);
            return ResponseEntity.ok(ApiResponseDto.builder()
                    .success(true).message("이의신청이 접수되었습니다.").build());
        } catch (IllegalStateException e) {
            return ResponseEntity.badRequest().body(ApiResponseDto.builder()
                    .success(false).message(e.getMessage()).build());
        }
    }

    @GetMapping("/{settlementId}/disputes")
    @ResponseBody
    public ResponseEntity<ApiResponseDto> getDisputes(@PathVariable Long settlementId) {
        return ResponseEntity.ok(ApiResponseDto.builder()
                .success(true).message("이의신청 목록 조회 성공")
                .data(disputeService.getDisputes(settlementId)).build());
    }
}