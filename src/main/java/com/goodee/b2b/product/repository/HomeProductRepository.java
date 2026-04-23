package com.goodee.b2b.product.repository;

import com.goodee.b2b.product.dto.HomeProductListDto;
import com.goodee.b2b.product.entity.Product;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.sql.Timestamp;
import java.util.List;

public interface HomeProductRepository extends JpaRepository<Product, Long> {

    @Query("""
      select p
      from Product p
      join fetch p.category
      where p.isAd = true
        and p.productStatus = 'SALE'
        and p.isDeleted = false
        and p.category.isUse = true
      order by p.level desc, p.salesCount desc, p.created DESC
    """)
    List<Product> findHomeAdProducts(Pageable pageable);

    @Query("""
      select p
      from Product p
      join fetch p.category
      where p.isAd = true
        and p.productStatus = 'SALE'
        and p.isDeleted = false
        and p.category.isUse = true
        and p.category.categoryCode like concat(:categoryCode, '%')
      order by p.level desc, p.salesCount desc, p.created DESC
    """)
    List<Product> findHomeAdProductsByCategoryCodeStartingWith(@Param("categoryCode") String categoryCode, Pageable pageable);

    @Query("""
      select p
      from Product p
      join fetch p.category
      where p.productStatus = 'SALE'
        and p.isDeleted = false
        and p.category.isUse = true
      order by p.salesCount desc, p.created DESC
    """)
    List<Product> findHomeBestProducts(Pageable pageable);


    @Query("""
      select new com.goodee.b2b.product.dto.HomeProductListDto(
          p.id,
          p.displayName,
          c.categoryCode,
          c.categoryName,
          p.mainImg,
          p.price
      )
      from Orderment o, Product p
      join p.category c
      where p.id = o.productId
        and o.orderStatus = 'ORDER_COMPLETE'
        and o.completedAt >= :startAt
        and p.productStatus = 'SALE'
        and p.isDeleted = false
        and c.isUse = true
      group by p.id, p.displayName, c.categoryCode, c.categoryName, p.mainImg, p.price, p.created
      order by sum(o.quantity) desc, p.created desc
  """)
    List<HomeProductListDto> findMonthlyPopularProducts(@Param("startAt") Timestamp startAt, Pageable pageable);



}
