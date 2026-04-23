package com.goodee.b2b.member;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface MemberHistoryRepository extends JpaRepository<MemberHistory, Long> {
    @EntityGraph(attributePaths = {"target"})
    List<MemberHistory> findByTargetInOrderByIdDesc(List<Member> members);

    List<MemberHistory> findAllByTarget(Member member);

    Page<MemberHistory> findAllByTargetId(Long targetId, Pageable pageable);

    Optional<MemberHistory> findTopByTargetIdAndTargetColumnAndProposeOrderByCreatedDesc(
            Long targetId, String targetColumn, MemberStatus propose);
}
