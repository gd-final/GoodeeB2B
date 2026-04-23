package com.goodee.b2b.member;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SanctionHistoryRepository extends JpaRepository<SanctionHistory, Long> {

    @Query("""
        SELECT sh, m
        FROM SanctionHistory sh
        JOIN FETCH sh.sanction ms
        JOIN FETCH ms.member m
        WHERE sh.complained = false
        AND sh.releaseDate < CURRENT_TIMESTAMP
        AND sh.revokeAuth IS NULL
    """)
    List<SanctionHistory> findAllReleaseDateAfterNow();

    // 멤버의 모든 제재 이력을 최신순으로 보기(상세보기)
    @Query("""
        SELECT sh
        FROM SanctionHistory sh
        JOIN FETCH sh.sanction ms
        JOIN FETCH ms.member m
        WHERE ms.member.id = :memberId
        ORDER BY sh.id DESC
    """)
    List<SanctionHistory> findAllHistoryByMemberId(@Param("memberId") Long memberId);

    @Query(value = """
    select h from SanctionHistory h
    join fetch h.sanction s
    join fetch s.member m
    where h.complained = false
    order by h.createdAt desc
    """,
            countQuery = """
    select count(h) from SanctionHistory h
    where h.complained = false
    """)
    Page<SanctionHistory> findAllWithMember(Pageable pageable);

    @Query("""
    select h from SanctionHistory h
    join fetch h.sanction s
    join fetch s.member m
    where m.id in :memberIds
    order by h.createdAt desc
""")
    List<SanctionHistory> findAllByMemberIds(@Param("memberIds") List<Long> memberIds);

}
