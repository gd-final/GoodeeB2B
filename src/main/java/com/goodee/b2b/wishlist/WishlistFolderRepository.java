package com.goodee.b2b.wishlist;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface WishlistFolderRepository extends JpaRepository<WishlistFolder, Long> {

    Optional<WishlistFolder> findByMember_IdAndDefaultFolderTrue(Long memberId);
    Optional<WishlistFolder> findByIdAndMember_Id(Long id, Long memberId);

    List<WishlistFolder> findAllByMember_IdOrderByDefaultFolderDescCreatedAsc(Long memberId);


    boolean existsByMember_IdAndFolderName(Long memberId, String folderName);
    boolean existsByMember_IdAndDefaultFolderTrue(Long memberId);



}
