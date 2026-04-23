package com.goodee.b2b.member;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface MemberAuthorityRepository extends JpaRepository<MemberAuthority, Long> {
    @EntityGraph(attributePaths = {"authority"})
    List<MemberAuthority> findByMember(Member member);

    boolean existsByMemberAndAuthority(Member member, Authority authority);
}
