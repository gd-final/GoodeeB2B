package com.goodee.b2b.product.repository;

import com.goodee.b2b.product.entity.OptionGroup;
import io.lettuce.core.dynamic.annotation.Param;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

@Repository
public interface OptionGroupRepository extends JpaRepository<OptionGroup, Long> {

    // 상품별 그룹 조회 (values 포함)
    @Query("SELECT og FROM OptionGroup og " +
            "LEFT JOIN FETCH og.values " +
            "WHERE og.product.id = :productId " +
            "ORDER BY og.sortNo")
    List<OptionGroup> findByProductIdWithValues(Long productId);

    // 상품별 그룹 삭제
    @Modifying
    @Query("DELETE FROM OptionGroup og WHERE og.product.id = :productId")
    void deleteByProductId(Long productId);


    @Query("SELECT og FROM OptionGroup og " +
            "LEFT JOIN FETCH og.values " +
            "WHERE og.product.id = :productId " +
            "AND og.isAvailable = true " +
            "ORDER BY og.sortNo ASC")
    List<OptionGroup> findByProduct_IdAndIsAvailableTrueOrderBySortNoAsc(
            @Param("productId") Long productId
    );

    @Query("SELECT DISTINCT og FROM OptionGroup og " +
            "LEFT JOIN FETCH og.values ov " +
            "WHERE og.product.id IN :productIds " +
            "AND og.isAvailable = true " +
            "ORDER BY og.product.id ASC, og.sortNo ASC")
    List<OptionGroup> findByProduct_IdInAndIsAvailableTrueOrderByProduct_IdAscSortNoAsc(
            @Param("productIds") Collection<Long> productIds);
}