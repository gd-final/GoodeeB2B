package com.goodee.b2b.member;

import com.goodee.b2b.file.FileResponseDto;
import com.goodee.b2b.security.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Controller
@RequiredArgsConstructor
@RequestMapping("/admin/member/approval")
@PreAuthorize("hasAuthority('ADMIN')")
public class MemberApprovalController {

    private final MemberApprovalService memberApprovalService;
    private final MemberRepository memberRepository;
    private final MemberService memberService;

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

    /**
     * 승인 대기/반려 회원 목록 페이지
     */
    @GetMapping
    public String list(@ModelAttribute MemberApprovalSearchDto searchDto,
                       @PageableDefault(size = 20) Pageable pageable,
                       Model model) {

        Page<MemberApprovalListDto> members =
                memberApprovalService.getApprovalMembers(searchDto, pageable);

        Map<String, Long> statusCounts = buildStatusCounts();

        model.addAttribute("page", members);
        model.addAttribute("members", members);
        model.addAttribute("searchDto", searchDto);
        model.addAttribute("statusCounts", statusCounts);

        return "admin/member/approval/list";
    }

    /**
     * 회원 상세 페이지
     */
    @GetMapping("/{id}")
    public String detail(@PathVariable Long id, Model model) {
        MemberApprovalDetailDto approvalMember = memberApprovalService.getApprovalDetail(id);
        List<FileResponseDto> signupFiles = memberApprovalService.getMemberSignupFiles(id);

        String rejectReason = null;
        if (approvalMember.getStatus() == MemberStatus.REJECTED) {
            rejectReason = memberApprovalService.getRejectReason(id);
        }

        model.addAttribute("approvalMember", approvalMember);
        model.addAttribute("signupFiles", signupFiles);
        model.addAttribute("rejectReason", rejectReason);

        return "admin/member/approval/detail";
    }

    /**
     * 회원가입 승인 처리
     */
    @PostMapping("/{id}/approve")
    public String approve(@PathVariable Long id, RedirectAttributes ra) {
        try {
            memberApprovalService.approve(id);
            ra.addFlashAttribute("flashMessage", "회원가입이 승인되었습니다.");
            ra.addFlashAttribute("flashType", "success");
        } catch (IllegalStateException | IllegalArgumentException e) {
            log.warn("회원 승인 실패. id={}, reason={}", id, e.getMessage());
            ra.addFlashAttribute("flashMessage", e.getMessage());
            ra.addFlashAttribute("flashType", "warn");
            return "redirect:/admin/member/approval/" + id;
        }
        return "redirect:/admin/member/approval";
    }

    /**
     * 회원가입 반려 처리
     */
    @PostMapping("/{id}/reject")
    public String reject(@PathVariable Long id,
                         @RequestParam String reason,
                         RedirectAttributes ra) {
        try {
            memberApprovalService.reject(id, reason);
            ra.addFlashAttribute("flashMessage", "회원가입이 반려되었습니다.");
            ra.addFlashAttribute("flashType", "success");
        } catch (IllegalStateException | IllegalArgumentException e) {
            log.warn("회원 반려 실패. id={}, reason={}", id, e.getMessage());
            ra.addFlashAttribute("flashMessage", e.getMessage());
            ra.addFlashAttribute("flashType", "warn");
            return "redirect:/admin/member/approval/" + id;
        }
        return "redirect:/admin/member/approval";
    }

    private Map<String, Long> buildStatusCounts() {
        long pending = memberRepository.countByStatus(MemberStatus.PENDING_APPROVAL);
        long rejected = memberRepository.countByStatus(MemberStatus.REJECTED);

        Map<String, Long> counts = new HashMap<>();
        counts.put("total", pending + rejected);
        counts.put("PENDING_APPROVAL", pending);
        counts.put("REJECTED", rejected);

        return counts;
    }
}