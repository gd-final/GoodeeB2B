package com.goodee.b2b.security;

import com.goodee.b2b.member.MemberStatus;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.web.util.UriUtils;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;

public class CustomAccessDeniedHandler implements AccessDeniedHandler {
    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response, AccessDeniedException accessDeniedException) throws IOException, ServletException {

        Authentication auth = (Authentication) request.getUserPrincipal();

        String requestUri = request.getRequestURI();
        String errorMsg = "해당 페이지에 접근할 수 없습니다.";

        if (requestUri.equals("/api/quote/request")) {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("""
          {"success":false,"message":"구매 권한이 없습니다.."}
           """);
            return;
        }

        if(requestUri.startsWith("/admin") || requestUri.startsWith("/cs/admin")){
            List<String> nowAuth = getCurrentAuthorities(auth);
            List<String> requiredAuth = getRequiredAuthorities(requestUri);
            String cause = String.format("필요 권한: %s | 현재 권한:%s",
                    requiredAuth.isEmpty() ? "[알 수 없음]" : requiredAuth,
                    nowAuth.isEmpty() ? "[없음]" : nowAuth);

            errorMsg += cause;
        }
        else if (requestUri.startsWith("/mypage")) {
            CustomUserDetails user = (CustomUserDetails) auth.getPrincipal();
            String nowStatus = user.getMemberStatus().toString();
            List<String> requiredStatus = getRequiredStatus(requestUri);
            String cause = String.format("필요 권한: %s | 현재 권한:%s",
                    requiredStatus.isEmpty() ? "[알 수 없음]" : requiredStatus,
                    nowStatus.isBlank() ? "[없음]" : nowStatus);
            errorMsg += cause;
        }

        response.sendRedirect("/?error=403&message=" + UriUtils.encodeQueryParam(errorMsg, StandardCharsets.UTF_8));
    }

    private List<String> getRequiredAuthorities(String uri) {
        if (uri.startsWith("/admin/") || uri.startsWith("/cs/admin/")) {
            return List.of("ADMIN", "MEMBER_APPROVAL", "ORDER_MANAGER", "PRODUCT_MANAGER", "MASTER");
        }
        return List.of();
    }

    private List<String> getRequiredStatus(String uri){
        if(uri.startsWith("/mypage")){
            return List.of(MemberStatus.ACTIVE.toString());
        }
        return List.of();
    }

    private List<String> getCurrentAuthorities(Authentication auth) {
        if (auth == null) return List.of();

        return auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .toList();
    }
}
