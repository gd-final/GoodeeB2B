package com.goodee.b2b.mypage;

import com.goodee.b2b.category.CategoryResponseDto;
import com.goodee.b2b.category.CategoryService;
import com.goodee.b2b.chat.ChatService;
import com.goodee.b2b.chat.InquiryType;
import com.goodee.b2b.member.*;
import com.goodee.b2b.security.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.List;

@Controller
@RequiredArgsConstructor
@Slf4j
@RequestMapping("/mypage")
public class MypageController {

    private final MemberService memberS;
    private final MemberAccountService accountS;
    private final MemberDestinationService destS;
    private final CategoryService categoryS;
    private final SellerApplicationService sellerApplicationService;

    @GetMapping()
    public String getMypage(@AuthenticationPrincipal CustomUserDetails user,
                            Model model){
        String authority = user.getAuthorities().getFirst().getAuthority();
        if("ADMIN".equals(authority)){
            return "redirect:/admin/member/management";
        }
        Member rawMember = memberS.findByEmail(user.getUsername()).orElseThrow(() -> new UsernameNotFoundException("User Not Found"));
        MemberResponseDto member = memberS.mappingFromMember(rawMember);

        member.setBuyer(user.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("BUYER") || a.getAuthority().equals("FULL_RIGHT")));
        member.setSeller(user.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("SELLER") || a.getAuthority().equals("FULL_RIGHT")));
        member.setAdmin(user.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ADMIN")));


        member.setAccounts(accountS.findByMember(rawMember));
        member.setAddresses(destS.findAllByMember(rawMember));
        model.addAttribute("member", member);

        List<CategoryResponseDto> categories = categoryS.getAllCategories();
        model.addAttribute("categories", categories);

        DeciedSellerResponseDto myApply = sellerApplicationService.getMyApply(user.getMemberId());
        boolean sellerApplied = !(myApply == null);
        model.addAttribute("sellerApplied", sellerApplied);
        model.addAttribute("myApply", myApply);

        return "mypage/mypage";
    }

    @GetMapping("/manage/child")
    public String getManageChild(@AuthenticationPrincipal CustomUserDetails user,
                                 Model model){

        // 호출자 멤버 리스폰 DTO 작성
        MemberResponseDto member = memberS.getMemberResponseDtoByEmail(user.getUsername());

        member.setBuyer(user.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("BUYER") || a.getAuthority().equals("FULL_RIGHT")));
        member.setSeller(user.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("SELLER") || a.getAuthority().equals("FULL_RIGHT")));

        model.addAttribute("member", member);
        return "mypage/manage/manage-child";
    }

    @GetMapping("/chat/buyer")
    public String getMyChatOfBuyer(@AuthenticationPrincipal CustomUserDetails user,
                                   Model model){
        MemberResponseDto member = memberS.getMemberResponseDtoByEmail(user.getUsername());

        model.addAttribute("member", member);
        model.addAttribute("roleType", "BUYER");

        return "/mypage/chat/chat";
    }

    @GetMapping("/chat/seller")
    public String getMyChatOfSeller(@AuthenticationPrincipal CustomUserDetails user,
                            Model model){
        MemberResponseDto member = memberS.getMemberResponseDtoByEmail(user.getUsername());

        model.addAttribute("member", member);
        model.addAttribute("roleType", "SELLER");

        return "/mypage/chat/chat";
    }

    @GetMapping("/chat/inquiry")
    public String getMyChatOfInquiry(@AuthenticationPrincipal CustomUserDetails user,
                            Model model){
        MemberResponseDto member = memberS.getMemberResponseDtoByEmail(user.getUsername());

        model.addAttribute("member", member);
        model.addAttribute("inquiryTypes", InquiryType.values());
        model.addAttribute("roleType", "USER");

        return "/mypage/chat/chat";
    }

    @GetMapping("/admin/chat")
    public String getAdminChat(@AuthenticationPrincipal CustomUserDetails user,
                               Model model){
        if(!"ADMIN".equals(user.getAuthorities().getFirst().getAuthority())) return "redirect:/";

        return "/mypage/chat/admin-chat";
    }

    @GetMapping("/admin/report/chat")
    public String getAdminReportChat(@AuthenticationPrincipal CustomUserDetails user,
                                     Model model){
        if(!"ADMIN".equals(user.getAuthorities().getFirst().getAuthority())) return "redirect:/";

        SanctionLevel[] sanctionLevels = SanctionLevel.values();
        model.addAttribute("sanctionLevels", sanctionLevels);

        return "/mypage/chat/admin-chat-report";
    }



}