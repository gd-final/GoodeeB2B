package com.goodee.b2b.wishlist;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.Set;

public interface WishlistRepository extends JpaRepository<Wishlist, Long> {

    List<Wishlist> findAllByMember_IdAndWishlistFolder_Id(Long memberId, Long wishlistFolderId);

    List<Wishlist> findAllByIdInAndMember_Id(List<Long> wishlistIds, Long memberId);

    Optional<Wishlist> findByMember_IdAndProduct_Id(Long memberId, Long productId);

    Optional<Wishlist> findByIdAndMemberId(Long wishlistId, Long memberId);

    boolean existsByMember_IdAndProduct_Id(Long meberId, Long productId);

    void deleteByMember_IdAndProduct_Id(Long memberId, Long productId);


    // 찜 전체 벌크 삭제
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
        delete from Wishlist w
        where w.member.id = :memberId
          and w.wishlistFolder.id = :wishlistFolderId
    """)
    int deleteAllByMember_IdAndWishlistFolder_Id(@Param("memberId") Long memberId,
                                                 @Param("wishlistFolderId") Long wishlistFolderId);

    Long countWishlistByWishlistFolder_Id(Long wishlistFolderId);

    // 찜 전체 벌크 업데이트
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
    update Wishlist w
    set w.wishlistFolder.id = :folderId
    where w.id in :wishlistIds
      and w.member.id = :memberId
    """)
    int bulkMoveWishlist(
            @Param("memberId") Long memberId,
            @Param("wishlistIds") List<Long> wishlistIds,
            @Param("folderId") Long folderId
    );

    @Query("SELECT w FROM Wishlist w JOIN FETCH w.product WHERE w.member.id = :memberId AND w.wishlistFolder.id = :folderId")
    List<Wishlist> findAllWithProductByMember_IdAndWishlistFolder_Id(
            @Param("memberId") Long memberId,
            @Param("folderId") Long folderId);


    @Query("SELECT w.product.id FROM Wishlist w " +
            "WHERE w.member.id = :memberId " +
            "AND w.product.id IN :productIds")
    Set<Long> findWishedProductIdsByMember_IdAndProduct_IdIn(
            @Param("memberId") Long memberId,
            @Param("productIds") List<Long> productIds);
}
