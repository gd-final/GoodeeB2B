package com.goodee.b2b.mypage;

import com.goodee.b2b.member.MemberService;
import com.goodee.b2b.security.CustomUserDetails;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;


// mypage-sidebar가 필요한 모든 화면에 member 정보를 자동으로 넣기 위한 공통 모델 주입기
// 각 페이지 controller에 사이드바에 들어가는 member정보를 주입안하면 에러가뜸 에러를 방지하기 위해선 각 컨트롤마다 member정보를 일일히 주입해야하는데
// 이를 방지하기위해 한곳에서 공통 처리하고자 @ControllerAdvice와 @ModelAttribute를 활용하여 모든 mypage관련 화면에 member정보를 자동으로 주입하도록 구현
/*
@ControllerAdvice
컨트롤러 전반에 공통으로 적용되는 클래스
즉 특정 화면을 렌더링하기 전에 공통 작업을 끼워 넣을 수 있음

@ModelAttribute
각 요청에서 뷰를 렌더링하기 전에 Model에 공통 데이터를 추가하는 메서드
여기서는 member를 넣는 역할

*/
@ControllerAdvice
@RequiredArgsConstructor
public class MypageSidebarModelAdvice {

    private final MemberService memberService;

    @ModelAttribute
    public void addSidebarMember(@AuthenticationPrincipal CustomUserDetails user,
                                 HttpServletRequest request,
                                 Model model) {
        // 로그인한 사용자가 아닐경우 종료
        if (user == null) {
            return;
        }

        // 사용방법:
        // 사이드바를 사용하는 페이지 경로를 작성하면됌
        // uri확인
        String uri = request.getRequestURI();
        if (!uri.startsWith("/mypage") && !uri.startsWith("/order") && !uri.startsWith("/quote")) {
            return;
        }

        if (!model.containsAttribute("member")) {
            model.addAttribute("member", memberService.getMemberResponseDtoByEmail(user.getUsername()));
        }
    }
}
