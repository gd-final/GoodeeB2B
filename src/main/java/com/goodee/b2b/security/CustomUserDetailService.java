package com.goodee.b2b.security;

import com.goodee.b2b.utils.exception.exs.DormantMemberException;
import com.goodee.b2b.member.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CustomUserDetailService implements UserDetailsService {

    private final MemberRepository memberR;
    private final MemberAuthorityRepository authR;

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        Member member = memberR.findByEmail(username).orElseThrow(() -> new UsernameNotFoundException("User Not Found"));
        List<MemberAuthority> list = authR.findByMember(member);

        if(member.getStatus().equals(MemberStatus.DORMANT)) throw new DormantMemberException("부모 계정에 의해 삭제 된 계정입니다.");

        return new CustomUserDetails(member, list);
    }
}
