package com.goodee.b2b.product.repository;

import com.goodee.b2b.product.ProductStatus;
import com.goodee.b2b.product.entity.Product;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long>,
        ProductRepositoryCustom {

    // 본인 상품 단건 조회
    Optional<Product> findByIdAndMember_IdAndIsDeletedFalse(Long id, Long memberId);

    // 단건 조회 (소프트 삭제 제외)
    Optional<Product> findByIdAndIsDeletedFalse(Long id);

    boolean existsByNameAndIsDeletedFalse(String name);
    boolean existsByNameAndIsDeletedFalseAndIdNot(String name, Long id);

    // 키워드로 판매 상품 조회 (대소문자 무시)
    boolean existsByNameContainingIgnoreCaseAndProductStatus(String keyword, ProductStatus productStatus);

    Optional<Product> findByIdAndMember_IdInAndIsDeletedFalse(Long id, List<Long> memberIds);

    @Query("SELECT p FROM Product p JOIN FETCH p.category " +
            "WHERE p.productStatus = 'SALE' AND p.isAd = true " +
            "AND p.category.isUse = true " +
            "ORDER BY p.level DESC, p.created DESC")
    List<Product> findIsAdProductsLimit20(Pageable pageable);

    // 스케줄러용
    @Query("""
    SELECT COUNT(p)
    FROM Product p
    WHERE p.productStatus = :status
    AND p.created < :threshold
    AND p.isDeleted = false
""")
    long countStalePending(@Param("status") ProductStatus status,
                           @Param("threshold") LocalDateTime threshold);
}