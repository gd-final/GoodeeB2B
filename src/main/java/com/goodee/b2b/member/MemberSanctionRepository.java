package com.goodee.b2b.member;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface MemberSanctionRepository extends JpaRepository<MemberSanction, Long> {

    Optional<MemberSanction> findByMemberId(Long memberId);

    // 멤버 당 하나니까 이거 전부 조회하면 될듯?
    Page<MemberSanction> findAllByOrderByUpdatedAtDesc(Pageable pageable);
}
