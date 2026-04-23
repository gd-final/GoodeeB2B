package com.goodee.b2b.member;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface BuyerGradeRepository extends JpaRepository<BuyerGrade, Long> {
    Optional<BuyerGrade> findByGradeName(String gradeName);
}
