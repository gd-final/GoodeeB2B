package com.goodee.b2b.security;

import com.goodee.b2b.member.Member;
import com.goodee.b2b.member.MemberStatus;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Component;

@Component
public class MemberAccessChecker {

    public boolean isActiveUser(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return false;
        }

        Object principal = authentication.getPrincipal();
        if (!(principal instanceof CustomUserDetails user)) {
            return false;
        }

        return user.getMemberStatus() == MemberStatus.ACTIVE;
    }

    public boolean isPendingEmailUser(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return false;
        }

        Object principal = authentication.getPrincipal();
        if (!(principal instanceof CustomUserDetails user)) {
            return false;
        }

        return user.getMemberStatus() == MemberStatus.PENDING_EMAIL;
    }

    public boolean isPendingApprovalUser(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return false;
        }

        Object principal = authentication.getPrincipal();
        if (!(principal instanceof CustomUserDetails user)) {
            return false;
        }

        return user.getMemberStatus() == MemberStatus.PENDING_APPROVAL;
    }

    public boolean isActiveAdmin(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return false;
        }

        Object principal = authentication.getPrincipal();
        if (!(principal instanceof CustomUserDetails user)) {
            return false;
        }

        boolean isAdmin = user.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ADMIN"));

        return isAdmin && user.getMemberStatus() == MemberStatus.ACTIVE;
    }

    public boolean isParentsUser(Authentication authentication){
        if (authentication == null || !authentication.isAuthenticated()) {
            return false;
        }

        Object principal = authentication.getPrincipal();
        if (!(principal instanceof CustomUserDetails user)) {
            return false;
        }

        return user.getParentsEmail() == null && user.getMemberStatus() == MemberStatus.ACTIVE;
    }

    public boolean isCanBuyUser(Authentication authentication){
        if (authentication == null || !authentication.isAuthenticated()) {
            return false;
        }

        Object principal = authentication.getPrincipal();
        if (!(principal instanceof CustomUserDetails user)) {
            return false;
        }

        boolean hasRole = user.getAuthorities().stream()
                .map(SimpleGrantedAuthority::getAuthority)
                .anyMatch(auth -> auth.equals("BUYER") || auth.equals("FULL_RIGHT"));

        return hasRole && user.getMemberStatus() == MemberStatus.ACTIVE;
    }

    public boolean isCanSaleUser(Authentication authentication){
        if (authentication == null || !authentication.isAuthenticated()) {
            return false;
        }

        Object principal = authentication.getPrincipal();
        if (!(principal instanceof CustomUserDetails user)) {
            return false;
        }

        boolean hasRole = user.getAuthorities().stream()
                .map(SimpleGrantedAuthority::getAuthority)
                .anyMatch(auth -> auth.equals("SELLER") || auth.equals("FULL_RIGHT"));

        return hasRole && user.getMemberStatus() == MemberStatus.ACTIVE;
    }


}
