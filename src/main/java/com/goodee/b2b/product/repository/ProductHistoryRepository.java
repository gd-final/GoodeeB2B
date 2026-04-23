package com.goodee.b2b.product.repository;

import com.goodee.b2b.product.entity.Product;
import com.goodee.b2b.product.entity.ProductHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProductHistoryRepository extends JpaRepository<ProductHistory, Long> {

    // 상품별 이력 최신순 조회
    List<ProductHistory> findByProductOrderByCreatedDesc(Product product);

}