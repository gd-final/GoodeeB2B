package com.goodee.b2b.auth;

import com.goodee.b2b.member.Member;
import com.goodee.b2b.member.MemberResponseDto;
import com.goodee.b2b.member.MemberService;
import com.goodee.b2b.member.MemberStatus;
import com.goodee.b2b.orderment.Orderment;
import com.goodee.b2b.orderment.OrdermentService;
import com.goodee.b2b.product.repository.ProductRepository;
import com.goodee.b2b.security.CustomUserDetails;
import com.goodee.b2b.utils.exception.exs.AccessDeniedException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Controller
@RequiredArgsConstructor
@RequestMapping("/auth")
public class AuthController {

    private final MemberService memberS;
    private final OrdermentService orderS;
    private final ProductRepository productR;

    @GetMapping("/login")
    public String getLogin(Authentication authentication){
        if (authentication != null && authentication.isAuthenticated()) {
            return "redirect:/"; // 이미 로그인했다면 메인으로 튕겨냄
        }
        return "auth/login";
    }

    @GetMapping("/test/login")
    public String getTestLogin(){
        return "auth/login-test";
    }

    @GetMapping("/signup")
    public String getSignup(){
        return "auth/signup";
    }

    @GetMapping("/findId")
    public String getFindId(){
        return "auth/find-id";
    }

    @GetMapping("/findPw")
    public String getFindPw(){
        return "auth/find-pw";
    }

    // 이메일에서 링크 클릭하면 접근
    @GetMapping("/verify/email")
    public String getVerifyEmail(@RequestParam("code") String code){

        memberS.checkVerifyCode(code);
        return "redirect:/login";
    }

    // 이메일 미인증 대상이 로그인하거나 이메일 링크에 조작이 있거나 잘못됐을 때
    @GetMapping("/fail/email")
    public String getFailEmail(@AuthenticationPrincipal CustomUserDetails user, Model model) {
        if(user.getMemberStatus() != MemberStatus.PENDING_EMAIL) return "redirect:/";

        model.addAttribute("memberName", user.getUsername());
        return "auth/resend-email";
    }

    @GetMapping("/pending/approval")
    public String getPendingApproval(@AuthenticationPrincipal CustomUserDetails user, Model model){
        if(user.getMemberStatus() != MemberStatus.PENDING_APPROVAL) return "redirect:/";
        model.addAttribute("memberName", user.getUsername());

        return "auth/pending-approval";
    }

    @GetMapping("/rejected")
    public String getRejected(@AuthenticationPrincipal CustomUserDetails user, Model model){
        if(user.getMemberStatus() != MemberStatus.REJECTED) return "redirect:/";

        model.addAttribute("memberName", user.getUsername());
        return "auth/rejected";
    }

    @GetMapping("/withdraw")
    public String getWithdraw(@AuthenticationPrincipal CustomUserDetails user, Model model){
        if(!user.isParent()) throw new AccessDeniedException("허용되지 않은 접근입니다.");

        MemberResponseDto member = memberS.getMemberResponseDtoByEmail(user.getUsername());

        member.setBuyer(user.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("BUYER") || a.getAuthority().equals("FULL_RIGHT")));
        member.setSeller(user.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("SELLER") || a.getAuthority().equals("FULL_RIGHT")));
        member.setAdmin(user.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ADMIN")));

        List<Member> childs = memberS.getAllSimpleChilds(user.getMemberId());
        member.setChilds(childs.stream().map(child -> memberS.mappingFromMember(child)).toList());

        List<Long> allMembers = new ArrayList<>();
        allMembers.add(user.getMemberId());
        allMembers.addAll(childs.stream().map(child -> child.getId()).toList());
        Map<String, Long> statusMap = productR.countByStatus(allMembers);
        Long sales = statusMap.get("SALES");

        List<Orderment> saleOrders = orderS.findTargetOrdersByParentSeller(user.getMemberId());
        List<Orderment> purchaseItems = orderS.findAllPurchaseItems(user.getMemberId());

        model.addAttribute("member", member);
        model.addAttribute("salesCount", sales);
        model.addAttribute("saleOrders", saleOrders);
        model.addAttribute("purchaseOrders", purchaseItems);


        return "auth/withdraw";
    }

}
