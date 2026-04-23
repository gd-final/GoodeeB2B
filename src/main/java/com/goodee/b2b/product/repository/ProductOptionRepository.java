package com.goodee.b2b.product.repository;

import com.goodee.b2b.product.entity.Product;
import com.goodee.b2b.product.entity.ProductOption;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

@Repository
public interface ProductOptionRepository extends JpaRepository<ProductOption, Long> {

    // 상품별 옵션 조회
    List<ProductOption> findByProduct(Product product);

    // 단건 상품 옵션 조회
    List<ProductOption>findByProduct_IdAndIsAvailableTrue(Long productId);

    // productId로 옵션 찾기
    List<ProductOption> findByProduct_IdAndIsAvailableTrueOrderByIdAsc(Long productId);

    void deleteByProduct(Product product);

    // 상품 ID로 조회 (Product 객체 없이)
    List<ProductOption> findByProductId(Long productId);

    // 상품 ID로 삭제
    @Modifying
    @Query("DELETE FROM ProductOption po WHERE po.product.id = :productId")
    void deleteByProductId(Long productId);

    List<ProductOption> findByProduct_IdInAndIsAvailableTrueOrderByProduct_IdAscIdAsc(Collection<Long> productIds);



}