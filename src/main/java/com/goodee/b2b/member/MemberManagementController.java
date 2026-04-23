package com.goodee.b2b.member;

import com.goodee.b2b.security.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.Set;
import java.util.stream.Collectors;

@Controller
@Slf4j
@RequiredArgsConstructor
@RequestMapping("/admin/member")
public class MemberManagementController {

    private final MemberManagementService managementService;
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

    @GetMapping("/management")
    public String management(@ModelAttribute MemberSearchDto searchDto,
                             @RequestParam(defaultValue = "0") int page,
                             @RequestParam(defaultValue = "10") int size,
                             @RequestParam(defaultValue = "0") int reportPage,
                             @RequestParam(defaultValue = "10") int reportSize,
                             Model model) {

        // 오른쪽: 회원 목록
        Pageable pageable = PageRequest.of(page, size);
        Page<MemberListDto> memberPage = managementService.searchMembers(searchDto, pageable);

        // 왼쪽: 제재 이력 피드
        Pageable reportPageable = PageRequest.of(reportPage, reportSize);
        Page<SanctionFeedDto> sanctionPage = managementService.getRecentSanctions(reportPageable);

        model.addAttribute("page", memberPage);
        model.addAttribute("searchDto", searchDto);
        model.addAttribute("sanctionPage", sanctionPage);
        model.addAttribute("isFocused", searchDto.getMemberId() != null);

        return "admin/member/management/list";
    }

    @GetMapping("/management/{memberId}")
    public String memberDetail(@PathVariable Long memberId, Model model) {
        MemberDetailDto detail = managementService.getMemberDetail(memberId);
        model.addAttribute("detail", detail);
        return "admin/member/management/detail";
    }
}