package com.goodee.b2b.security;

import com.goodee.b2b.utils.exception.exs.DormantMemberException;
import com.goodee.b2b.member.MemberService;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.InternalAuthenticationServiceException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;

import java.io.IOException;

@Slf4j
@RequiredArgsConstructor
public class CustomLoginFailureHandler implements AuthenticationFailureHandler {

    private final MemberService memberS;
    @Override
    public void onAuthenticationFailure(HttpServletRequest request, HttpServletResponse response, AuthenticationException exception) throws IOException, ServletException {

        String email = request.getParameter("username");
        String error = "unknown";
        int count = 0;
        if (exception instanceof LockedException) {
            error = "locked"; // 비밀번호 5회
        }
        else if (exception instanceof DisabledException) {
            error = "disabled"; // 정지 계정

        }
        else if(exception instanceof BadCredentialsException){
            error = "bad_credentials";
            count = memberS.increaseLoginFailureCount(email);
        }
        else if(exception instanceof InternalAuthenticationServiceException){
            if(exception.getCause() instanceof DormantMemberException){
                error = "dormant";
            }
        }
        // 에러 메세지 표시
        response.sendRedirect("/auth/login?error="+error + (exception instanceof BadCredentialsException ? "&cnt=" + count : ""));
    }
}
