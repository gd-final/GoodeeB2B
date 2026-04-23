package com.goodee.b2b.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;

import java.io.IOException;

public class CustomAuthenticationEntryPoint implements AuthenticationEntryPoint {

    @Override
    public void commence(HttpServletRequest request,
                         HttpServletResponse response,
                         AuthenticationException authException) throws IOException {

        String uri = request.getRequestURI();


        boolean isJsonTarget =
                uri.startsWith("/api/cart/")
                        || uri.startsWith("/api/wishlists/")
                        || uri.startsWith("/api/quote/");

        if (isJsonTarget) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("""
                {"success":false,"message":"로그인이 필요합니다."}
            """);
            return;
        }

        response.sendRedirect("/auth/login");
    }
}