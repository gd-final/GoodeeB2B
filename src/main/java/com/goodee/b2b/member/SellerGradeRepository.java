package com.goodee.b2b.member;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SellerGradeRepository extends JpaRepository<SellerGrade, Long> {
    Optional<SellerGrade> findByGradeName(String gradeName);
}