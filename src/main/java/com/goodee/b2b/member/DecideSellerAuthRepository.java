package com.goodee.b2b.member;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DecideSellerAuthRepository extends JpaRepository<DecideSellerAuth, Long>, DecideSellerAuthRepositoryCustom {
    Optional<DecideSellerAuth> findByApplierId(Long applierId);

    // 상세 조회 (연관 엔티티 페치 조인)
    @Query("SELECT d FROM DecideSellerAuth d " +
            "LEFT JOIN FETCH d.applier " +
            "LEFT JOIN FETCH d.decider " +
            "WHERE d.id = :id")
    Optional<DecideSellerAuth> findByIdWithDetails(@Param("id") Long id);

    // 최신 신청만 조회 (단건) - Spring Data JPA 네이밍 컨벤션 사용
    Optional<DecideSellerAuth> findFirstByApplierIdOrderByCreatedAtDesc(Long applierId);

    // 전체 이력 조회 (반려 이력 포함)
    @Query("SELECT d FROM DecideSellerAuth d " +
            "LEFT JOIN FETCH d.decider " +
            "WHERE d.applier.id = :applierId " +
            "ORDER BY d.createdAt DESC")
    List<DecideSellerAuth> findAllByApplierIdOrderByCreatedAtDesc(@Param("applierId") Long applierId);

}
