package com.goodee.b2b.security;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

@Component
public class ProductAccessChecker {

    public boolean isSellerUser(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) return false;

        Object principal = authentication.getPrincipal();
        if (!(principal instanceof CustomUserDetails user)) return false;

        return user.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("SELLER"));
    }
}