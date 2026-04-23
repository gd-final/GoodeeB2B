package com.goodee.b2b.cart;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface CartItemRepository extends JpaRepository<CartItem, Long> {

    boolean existsByCart_IdAndProduct_IdAndProductOption_Id(
            Long cartId, Long productId, Long productOptionId);
    boolean existsByCart_IdAndProduct_IdAndProductOptionIsNull(
            Long cartId, Long productId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
        update CartItem ci
        set ci.quantity = :quantity
        where ci.id = :cartItemId
          and ci.cart.member.id = :memberId
    """)
    void updateQuantityByCartItem_IdAndMember_Id(@Param("memberId") Long memberId,
                                                @Param("cartItemId") Long cartItemId,
                                              @Param("quantity") Integer quantity);

    @Query("""
    select count(distinct ci.product.id)
    from CartItem ci
    where ci.cart.id = :cartId
    """)
    int countDistinctProductByCart_Id(@Param("cartId") Long cartId);


    @Query("SELECT ci FROM CartItem ci " +
            "JOIN FETCH ci.product p " +
            "LEFT JOIN FETCH ci.productOption po " +
            "WHERE ci.cart.id = :cartId " +
            "AND p.productStatus = 'SALE' " +
            "ORDER BY ci.created ASC")
    List<CartItem> findAllByCart_IdWithProduct(@Param("cartId") Long cartId);


    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
        delete from CartItem ci
        where ci.id in :cartItemIds
          and ci.cart.member.id = :memberId
    """)
    int deleteByCartItemIdsAndMember_Id(@Param("cartItemIds") List<Long> cartItemIds,
                                       @Param("memberId") Long memberId);

}
