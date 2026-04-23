package com.goodee.b2b.security;

import com.goodee.b2b.member.Member;
import com.goodee.b2b.member.MemberService;
import com.goodee.b2b.member.MemberStatus;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.security.web.savedrequest.HttpSessionRequestCache;
import org.springframework.security.web.savedrequest.RequestCache;
import org.springframework.security.web.savedrequest.SavedRequest;

import java.io.IOException;

@Slf4j
@RequiredArgsConstructor
public class CustomLoginSuccessHandler implements AuthenticationSuccessHandler {
    // 세션에 저장된 이전 요청 정보를 가져오기 위한 객체
    private final RequestCache requestCache = new HttpSessionRequestCache();
    private final UserSessionIndex userSessionIndex;

    private final MemberService memberS;


    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response, Authentication authentication) throws IOException, ServletException {
        Object principal = authentication.getPrincipal();
        CustomUserDetails user = (CustomUserDetails) authentication.getPrincipal();

        userSessionIndex.put(user.getUsername(), principal);

        // 비밀번호 오류 횟수 초기화
        memberS.resetLoginFailureCount(user.getUsername());

        log.info("Login Target Status: {}", user.getMemberStatus());
        if(user.getMemberStatus().equals(MemberStatus.PENDING_EMAIL)){
            response.sendRedirect("/auth/fail/email");
            return;
        } else if (user.getMemberStatus().equals(MemberStatus.PENDING_APPROVAL)) {
            response.sendRedirect("/auth/pending/approval");
            return;
        }
        else if(user.getMemberStatus().equals(MemberStatus.REJECTED)){
            response.sendRedirect("/auth/rejected");
            return;
        }

        // 2. 이전 페이지 정보 추출
        SavedRequest savedRequest = requestCache.getRequest(request, response);

        if (savedRequest != null) {
            // 권한이 없어서 로그인 페이지로 튕기기 전의 URL로 이동
            String targetUrl = savedRequest.getRedirectUrl();
            response.sendRedirect(targetUrl);
        } else {
            // 이전 정보가 없다면 메인 페이지로 이동
            response.sendRedirect("/");
        }

    }
}
