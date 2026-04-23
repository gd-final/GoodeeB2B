package com.goodee.b2b.config;

import com.goodee.b2b.member.MemberService;
import com.goodee.b2b.security.*;
import org.springframework.boot.web.servlet.ServletListenerRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.WebSecurityCustomizer;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.session.SessionRegistryImpl;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.security.web.authentication.logout.LogoutSuccessHandler;
import org.springframework.security.web.session.HttpSessionEventPublisher;

@Configuration
public class SecurityConfig {


    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, MemberAccessChecker accessChecker,
                                                   AuthenticationSuccessHandler successHandler,
                                                   AuthenticationFailureHandler failureHandler,
                                                   LogoutSuccessHandler logoutSuccessHandler) throws Exception {
        http.authorizeHttpRequests(auth ->
                auth.requestMatchers("/css/**", "/js/**", "/image/**", "/auth/test/**","/index").permitAll()
                        .requestMatchers("/products","/products/**").permitAll()
                        .requestMatchers("/api/products/filter", "/api/products/ad", "/api/index/home-products", "/api/search/popular/realtime", "/api/search/popular/weekly").permitAll()
                        .requestMatchers("/auth/signup", "/auth/findId", "auth/findPw").anonymous()
                        .requestMatchers("/", "/auth/login").permitAll()
                        .requestMatchers("/api/chat/admin/**").access(((authentication, context) ->
                                new AuthorizationDecision(accessChecker.isActiveAdmin(authentication.get()))))
                        .requestMatchers("/api/quote/request").access(((authentication, context) ->
                                new AuthorizationDecision(accessChecker.isCanBuyUser(authentication.get()))))
                        .requestMatchers("/mypage/chat/buyer").access(((authentication, context) ->
                                new AuthorizationDecision(accessChecker.isCanBuyUser(authentication.get()))))
                        .requestMatchers("/api/cart/**", "/api/wishlists/**", "/api/quote/**", "/api/chat").authenticated()
                        .requestMatchers("/api/auth/**").permitAll()
                        .requestMatchers("/mypage/admin/**","/mypage/banners/**","/api/banners/**").access(((authentication, context) ->
                                new AuthorizationDecision(accessChecker.isActiveAdmin(authentication.get()))))
                        .requestMatchers("/mypage/manage/child").access(((authentication, context) ->
                                new AuthorizationDecision(accessChecker.isParentsUser(authentication.get()))))
                        .requestMatchers("/mypage/chat/seller").access(((authentication, context) ->
                                new AuthorizationDecision(accessChecker.isCanSaleUser(authentication.get()))))
                        // /mypage/** 접근 권한: Active || PENDING_APPROVAL
                        .requestMatchers("/mypage/**").access(((authentication, context) ->
                                new AuthorizationDecision(accessChecker.isActiveUser(authentication.get()) || accessChecker.isPendingApprovalUser(authentication.get()))))
//                                .requestMatchers("/mypage").access((authentication, context) ->
//                                        new AuthorizationDecision(accessChecker.isActiveUser(authentication.get())))
                        .requestMatchers("/admin/**", "/cs/admin/**", "/mypage/admin/chat", "/mypage/admin/report/chat").hasAnyAuthority("ADMIN", "MEMBER_APPROVAL", "ORDER_MANAGER", "PRODUCT_MANAGER", "MASTER")
                        .requestMatchers("/upload/**").permitAll()
                        .anyRequest().authenticated()
                )
                // 세션 관리 연결
                .sessionManagement(session -> session
                        .maximumSessions(1)
                        .expiredUrl("/?error=400&message=SESSION_EXPIRED")
                        .sessionRegistry(sessionRegistry()))
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(customAuthenticationEntryPoint())
                        .accessDeniedHandler(customAccessDeniedHandler())
                )
                .formLogin(login -> login
                                .loginPage("/auth/login")
                                .successHandler(successHandler)
                                .failureHandler(failureHandler)
//                .defaultSuccessUrl("/")
                                .permitAll()
                )
                .logout(logout -> logout
                        .logoutUrl("/auth/logout")
                        .logoutSuccessHandler(logoutSuccessHandler)
                        .invalidateHttpSession(true) // 세션 무효화
                        .clearAuthentication(true)   // 인증 정보 제거
                        .deleteCookies("JSESSIONID") // 쿠키 삭제
                );
        http.csrf(csrf -> csrf
                .ignoringRequestMatchers("/api/order/payment/complete")
        );
        return http.build();
    }

    @Bean
    public AuthenticationSuccessHandler customLoginSuccessHandler(MemberService memberService, UserSessionIndex userSessionIndex){
        return new CustomLoginSuccessHandler(userSessionIndex, memberService);
    }

    @Bean
    public LogoutSuccessHandler customLogoutSuccessHandler(UserSessionIndex userSessionIndex){
        return new CustomLogoutSuccessHandler(userSessionIndex);
    }

    @Bean
    public AuthenticationFailureHandler customLoginFailureHandler(MemberService memberService){
        return new CustomLoginFailureHandler(memberService);
    }

    @Bean
    public AccessDeniedHandler customAccessDeniedHandler(){
        return new CustomAccessDeniedHandler();
    }

    @Bean
    // 서버에서 세션 관리
    public SessionRegistry sessionRegistry(){
        return new SessionRegistryImpl();
    }

    @Bean
    // 세션 동기화 목적 사용
    public static ServletListenerRegistrationBean<HttpSessionEventPublisher> httpSessionEventPublisher(){
        return new ServletListenerRegistrationBean<>(new HttpSessionEventPublisher());
    }

    // 필터체인 무시 주소 등록
    // 최신 스프링에서는 이러한 방식 보다는 시큐리티 필터 체인에서 permitAll 하는 방식을 권장함
    @Bean
    public WebSecurityCustomizer webSecurityCustomizer(){
        return web -> web.ignoring().requestMatchers(
                "/h2-console/**", "/error"
        );
    }

    @Bean
    public PasswordEncoder passwordEncoder(){
        return new BCryptPasswordEncoder();
    }

    // 특정 uri만 json응답 형태 bean등록
    @Bean
    public AuthenticationEntryPoint customAuthenticationEntryPoint() {
        return new CustomAuthenticationEntryPoint();
    }
}
