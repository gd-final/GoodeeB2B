package com.goodee.b2b.security;

import com.goodee.b2b.member.*;
import lombok.Data;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.List;

@Data
public class CustomUserDetails implements UserDetails {

    // User Details Default
    private String username;
    private String password;
    List<SimpleGrantedAuthority> authorities;

    // Extras
    private String displayName;
    private Long memberId;
    // 계정 잠금
    private Integer missMatchCount;
    // 등급, 상태
    private BuyerGrade buyerGrade;
    private SellerGrade sellerGrade;
    private MemberStatus memberStatus;
    // 국가
    private String nation;
    // 부모 이메일
    private String parentsEmail;

    // 계점 잠금(비밀번호)
    private boolean isLocked;
    @Override
    public boolean isAccountNonLocked() {
        return this.missMatchCount < 5 && this.memberStatus != MemberStatus.LOCKED;
    }

    // 계정 정지(정책)
    private boolean isPanalty;
    @Override
    public boolean isEnabled() {
        return this.memberStatus != MemberStatus.SUSPENDED;
    }

    // 부모 계정 여부
    private boolean parent;

    // 계정 만료(필요?)


    public CustomUserDetails(Member member, List<MemberAuthority> authorities) {
        this.username = member.getEmail();
        this.password = member.getPassword();
        this.authorities = authorities.stream()
                .map(memberAuth -> new SimpleGrantedAuthority(memberAuth.getAuthority().getAuthorityName()))
                .toList();

        this.displayName = member.getName();
        this.memberId = member.getId();
        this.missMatchCount = member.getMissMatchCount();
        this.buyerGrade = member.getBuyerGrade();
        this.sellerGrade = member.getSellerGrade();
        this.memberStatus = member.getStatus();
        this.parentsEmail = member.getParentsEmail();
        this.parent = member.getParentsEmail() == null;
    }

}
