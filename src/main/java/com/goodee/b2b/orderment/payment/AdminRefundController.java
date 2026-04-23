package com.goodee.b2b.orderment.payment;

import com.goodee.b2b.member.Member;
import com.goodee.b2b.member.MemberRepository;
import com.goodee.b2b.member.MemberResponseDto;
import com.goodee.b2b.member.MemberService;
import com.goodee.b2b.portOne.PortOneService;
import com.goodee.b2b.security.CustomUserDetails;
import com.goodee.b2b.utils.ApiResponseDto;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.Set;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/admin/refund")
@RequiredArgsConstructor
public class AdminRefundController {

    private final AdminRefundService adminRefundService;
    private final MemberRepository memberRepository;
    private final MemberService memberService;
    private final PortOneService portOneService;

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

    // 환불 대기 목록
    @GetMapping
    public String refundList(@ModelAttribute AdminRefundSearchDto searchDto, Model model) {
        Page<AdminRefundListDto> page = adminRefundService.getRefunds(searchDto);
        model.addAttribute("page", page);
        model.addAttribute("searchDto", searchDto);
        model.addAttribute("pendingCount", adminRefundService.countByState("PENDING"));
        model.addAttribute("completedCount", adminRefundService.countByState("COMPLETED"));
        return "admin/refund/refund-list";
    }

    @GetMapping("/list")
    @ResponseBody
    public ResponseEntity<ApiResponseDto> refundListApi(@ModelAttribute AdminRefundSearchDto searchDto) {
        Page<AdminRefundListDto> page = adminRefundService.getRefunds(searchDto);
        return ResponseEntity.ok(ApiResponseDto.builder()
                .success(true).message("환불 목록 조회 성공").data(page).build());
    }

    // 환불 처리
    @PostMapping("/{refundId}/complete")
    @ResponseBody
    public ResponseEntity<ApiResponseDto> completeRefund(@PathVariable Long refundId) {
        try {
            adminRefundService.completeRefund(refundId);
            return ResponseEntity.ok(ApiResponseDto.builder()
                    .success(true).message("환불 처리가 완료되었습니다.").build());
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponseDto.builder()
                    .success(false).message(e.getMessage()).build());
        }

    }
}