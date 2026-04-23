package com.goodee.b2b.member;

import com.goodee.b2b.member.*;
import com.goodee.b2b.security.CustomUserDetails;
import com.goodee.b2b.utils.ApiResponseDto;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.Set;
import java.util.stream.Collectors;

@Controller
@RequiredArgsConstructor
@Slf4j
@RequestMapping("/admin/member")
@PreAuthorize("hasAuthority('ADMIN')")
public class AdminMemberController {

    private final SellerApplicationService sellerApplicationService;
    private final MemberService memberService;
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
    /**
     * 판매자 승인 목록 페이지
     */
    @GetMapping("/seller-approval")
    public String showSellerApprovalPage(Model model) {
        return "admin/member/seller-approval/list";
    }

    /**
     * 판매자 신청 목록 API (페이징 + 필터링)
     */
    @GetMapping("/seller-approval/api")
    @ResponseBody
    public Page<SellerApplicationListDto> getSellerApplications(
            @PageableDefault(size = 20, sort = "createdAt") Pageable pageable,
            @RequestParam(required = false, defaultValue = "ALL") String status,
            @RequestParam(required = false) String searchKeyword,
            @RequestParam(required = false) String category) {

        return sellerApplicationService.getApplications(pageable, status, searchKeyword, category);
    }

    /**
     * 특정 사용자의 판매자 신청 이력 조회
     */
    @GetMapping("/seller-approval/user/{userId}/history")
    @ResponseBody
    public ResponseEntity<ApiResponseDto> getUserApplicationHistory(@PathVariable Long userId) {
        return sellerApplicationService.getUserApplicationHistoryWithUserInfo(userId);
    }

    /**
     * 판매자 신청 상세 페이지
     */
    @GetMapping("/seller-approval/{id}")
    public String showSellerApplicationDetail(@PathVariable Long id, Model model) {
        SellerApplicationDetailDto application = sellerApplicationService.getApplicationDetail(id);
        model.addAttribute("application", application);
        return "admin/member/seller-approval/detail";
    }

    /**
     * 판매자 신청 상세 API
     */
    @GetMapping("/seller-approval/{id}/api")
    @ResponseBody
    public SellerApplicationDetailDto getSellerApplicationDetail(@PathVariable Long id) {
        return sellerApplicationService.getApplicationDetail(id);
    }

    /**
     * 판매자 신청 승인/반려 처리
     */
    @PostMapping("/seller-approval/{id}/decision")
    @ResponseBody
    public ResponseEntity<ApiResponseDto> processSellerApplication(
            @PathVariable Long id,
            @RequestBody SellerApplicationDecisionRequestDto requestDto,
            Authentication authentication) {

        CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();
        Long adminId = userDetails.getMemberId();

        if (requestDto.isApproved()) {
            return sellerApplicationService.approveApplication(id, adminId);
        } else {
            return sellerApplicationService.rejectApplication(id, adminId, requestDto.getReason());
        }
    }

    /**
     * 판매자 신청 개별 승인 처리
     */
    @PostMapping("/seller-approval/{id}/approve")
    @ResponseBody
    public ResponseEntity<ApiResponseDto> approveSellerApplication(
            @PathVariable Long id,
            Authentication authentication) {

        CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();
        Long adminId = userDetails.getMemberId();

        return sellerApplicationService.approveApplication(id, adminId);
    }

    /**
     * 판매자 신청 개별 반려 처리
     */
    @PostMapping("/seller-approval/{id}/reject")
    @ResponseBody
    public ResponseEntity<ApiResponseDto> rejectSellerApplication(
            @PathVariable Long id,
            @RequestParam String reason,
            Authentication authentication) {

        CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();
        Long adminId = userDetails.getMemberId();

        return sellerApplicationService.rejectApplication(id, adminId, reason);
    }


}