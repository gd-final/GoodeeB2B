package com.goodee.b2b.member;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface MemberRepository extends JpaRepository<Member, Long>, MemberRepositoryForDsl {

    @EntityGraph(attributePaths = {"buyerGrade", "sellerGrade"})
    Optional<Member> findByEmail(String email);

    // 인증코드 확인용
    Optional<Member> findByVerifyCode(String verifyCode);

    // 아이디찾기
    Optional<Member> findByBizNo(String bizNo);

    @EntityGraph(attributePaths = {"buyerGrade", "sellerGrade"})
    List<Member> findAllByParentsEmail(String parentsEmail);

    boolean existsByEmail(String email);

    boolean existsByBizNo(String bizNo);

    List<Member> findByParentsEmail(String parentsEmail);

    @Query("""
        SELECT m.id
        FROM Member m
        WHERE m.email = :email
    """)
    Long findIdByEmail(@Param("email") String email);

    @Query("""
    SELECT m FROM Member m
    JOIN MemberAuthority ma ON ma.member = m
    JOIN Authority a ON ma.authority = a
    WHERE a.authorityName = 'ADMIN'
    AND m.status = 'ACTIVE'
    """)
    List<Member> findAllAdmins();

    // 등급 업데이트용 쿼리 - 배치에서 사용
    @Modifying
    @Query("UPDATE Member m SET m.buyerGrade = :grade WHERE m.id = :memberId")
    void updateBuyerGrade(@Param("memberId") Long memberId, @Param("grade") BuyerGrade grade);

    @Modifying
    @Query("UPDATE Member m SET m.sellerGrade = :grade WHERE m.id = :memberId")
    void updateSellerGrade(@Param("memberId") Long memberId, @Param("grade") SellerGrade grade);


    // 부모가 매출이 없더라도 자식이 매출이 있으면 등급 유지 → 자식 매출도 체크하는 쿼리
    @Modifying
    @Query("""
    UPDATE Member m SET m.sellerGrade = :grade
    WHERE m.parentsEmail IS NULL
    AND m.id NOT IN (
        SELECT s.seller.id FROM Settlement s WHERE s.createdAt >= :start
    )
    AND m.id NOT IN (
        SELECT p.id FROM Member p
        JOIN Member c ON c.parentsEmail = p.email
        JOIN Settlement s ON s.seller.id = c.id
        WHERE s.createdAt >= :start
    )
    """)
    void resetSellerGradeForInactiveParents(@Param("start") LocalDateTime start,
                                            @Param("grade") SellerGrade grade);

    @Modifying
    @Query("""
    UPDATE Member m SET m.buyerGrade = :grade
    WHERE m.parentsEmail IS NULL
    AND m.id NOT IN (
        SELECT o.buyerId FROM Orderment o WHERE o.completedAt >= :start
    )
    AND m.id NOT IN (
        SELECT p.id FROM Member p
        JOIN Member c ON c.parentsEmail = p.email
        JOIN Orderment o ON o.buyerId = c.id
        WHERE o.completedAt >= :start
    )
    """)
    void resetBuyerGradeForInactive(@Param("start") LocalDateTime start,
                                    @Param("grade") BuyerGrade grade);

    // 판매자 등급 조회
    @Query("SELECT m FROM Member m JOIN FETCH m.sellerGrade WHERE m.id = :id")
    Optional<Member> findByIdWithSellerGrade(@Param("id") Long id);

    // 회원 승인 상태 카운트
    long countByStatus(MemberStatus status);


}
