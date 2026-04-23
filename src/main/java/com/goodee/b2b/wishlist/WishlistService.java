package com.goodee.b2b.wishlist;


import com.goodee.b2b.member.Member;
import com.goodee.b2b.member.MemberRepository;
import com.goodee.b2b.product.entity.Product;
import com.goodee.b2b.product.repository.ProductRepository;
import com.goodee.b2b.utils.ApiResponseDto;
import com.goodee.b2b.utils.exception.exs.AccessDeniedException;
import com.goodee.b2b.utils.exception.exs.DuplicatedException;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;


@Service
@RequiredArgsConstructor
@Transactional
public class WishlistService {

    private final WishlistRepository wishlistRepository;
    private final WishlistFolderRepository wishlistFolderRepository;
    private final MemberRepository memberRepository;
    private final ProductRepository productRepository;

    // 관심상품 등록
    public WishToggleResponseDto createWish(Long memberId, Long productId, Long wishlistFolderId) {

        Member member = memberRepository.getReferenceById(memberId);
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 상품입니다."));

        WishlistFolder targetFolder = getTargetWishlistFolder(memberId, wishlistFolderId);

        if (wishlistRepository.existsByMember_IdAndProduct_Id(memberId, productId)) {
            throw new DuplicatedException("이미 등록된 관심상품입니다.");
        }

        wishlistRepository.save(Wishlist.builder()
                .member(member)
                .product(product)
                .wishlistFolder(targetFolder)
                .build());
        return mapToWishToggleResponseDto(true,"관심상품이 등록되었습니다.");
    }

    // 관심상품 제거
    public WishToggleResponseDto removeWish(Long memberId, Long productId) {
        Wishlist wishlist = wishlistRepository.findByMember_IdAndProduct_Id(memberId, productId)
                .orElseThrow(() -> new EntityNotFoundException("관심상품을 찾을 수 없습니다."));

        wishlistRepository.delete(wishlist);

        return mapToWishToggleResponseDto(false, "관심상품이 해제되었습니다.");
    }

    // 마이페이지 관심상품 제거
    public ApiResponseDto removeWishById(Long memberId, Long wishlistId) {
        Wishlist wishlist = wishlistRepository.findByIdAndMemberId(wishlistId, memberId).
                orElseThrow(() -> new EntityNotFoundException("관심상품을 찾을 수 없습니다."));
        wishlistRepository.delete(wishlist);

        return ApiResponseDto.builder()
                .success(true)
                .message("관심상품이 해제되었습니다.")
                .build();
    }

    // 마이페이지 그룹내에 관심상품 전부 제거
    public ApiResponseDto removeAllWishByFolder(Long memberId, Long wishlistFolderId) {
        wishlistFolderRepository.findByIdAndMember_Id(wishlistFolderId, memberId)
                .orElseThrow(() -> new EntityNotFoundException("해당 그룹을 찾을 수 없습니다."));

        wishlistRepository.deleteAllByMember_IdAndWishlistFolder_Id(memberId, wishlistFolderId);

        return ApiResponseDto.builder()
                .success(true)
                .message("관심상품이 모두 해제되었습니다.")
                .build();
    }

    // 관심상품목록 해당 그룹으로 이동
    public ApiResponseDto moveWishlistItems(Long memberId, List<Long>wishlistIds, Long wishlistFolderId) {
        wishlistFolderRepository.findByIdAndMember_Id(wishlistFolderId, memberId)
                .orElseThrow(() -> new EntityNotFoundException("그룹을 찾을 수 없습니다."));
        List<Wishlist> wishlists = wishlistRepository.findAllByIdInAndMember_Id(wishlistIds, memberId);

        if (wishlists.size() != wishlistIds.size() ) {
            throw new EntityNotFoundException("이동할 관심상품 중 잘못된 요청이 있습니다.");
        }

        wishlistRepository.bulkMoveWishlist(memberId, wishlistIds, wishlistFolderId);

        return ApiResponseDto.builder()
                .success(true)
                .message("관심상품이 해당 그룹으로 이동되었습니다.")
                .build();
    }

    // 그룹에 해당하는 관심상품 조회
    @Transactional(readOnly = true)
    public List<WishlistItemResponseDto> getWishlistItems(Long memberId, Long wishlistFolderId) {
        List<Wishlist> wishlists = wishlistRepository
                .findAllWithProductByMember_IdAndWishlistFolder_Id(memberId, wishlistFolderId);

        if (wishlists.isEmpty()) {
            return List.of();
        }
        List<Long> productIds = wishlists.stream()
                .map(w -> w.getProduct().getId())
                .toList();



        return wishlists.stream()
                .map(w -> mapToWishlistItemResponseDto(w, wishlistFolderId))
                .toList();
    }

    // 관심상품 여부 True,false
    @Transactional(readOnly = true)
    public Boolean isWished(Long memberId, Long productId) {
        return wishlistRepository.existsByMember_IdAndProduct_Id(memberId, productId);
    }

    // 기본 그룹 생성 -> 회원가입시
    public void createDefaultFolder(Long memberId) {
        Member member = memberRepository.getReferenceById(memberId);

        wishlistFolderRepository.save(WishlistFolder.builder()
                .member(member)
                .folderName("기본 그룹")
                .defaultFolder(true)
                .build());
    }

    // 그룹 선택
    private WishlistFolder getTargetWishlistFolder(Long memberId, Long wishlistFolderId) {
        if (wishlistFolderId == null) {
            return wishlistFolderRepository
                    .findByMember_IdAndDefaultFolderTrue(memberId)
                    .orElseThrow(() -> new EntityNotFoundException("기본 그룹이 존재하지 않습니다"));
        }

        WishlistFolder folder = wishlistFolderRepository.findById(wishlistFolderId)
                .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 그룹입니다"));

        if (!folder.getMember().getId().equals(memberId)) {
            throw new AccessDeniedException("본인 그룹에만 등록할 수 있습니다");
        }

        return folder;
    }

    // 그룹 생성
    public ApiResponseDto createWishlistFolder(Long memberId, String folderName) {
        if (wishlistFolderRepository.existsByMember_IdAndFolderName(memberId, folderName)) {
            throw new DuplicatedException("이미 존재하는 그룹명입니다.");
        }
        Member member = memberRepository.getReferenceById(memberId);

        wishlistFolderRepository.save(WishlistFolder.builder()
                .member(member)
                .folderName(folderName)
                .defaultFolder(false)
                .build());

        return ApiResponseDto.builder()
                .success(true)
                .message("그룹이 생성되었습니다.")
                .build();
    }

    // 본인 그룹 조회
    @Transactional(readOnly = true)
    public List<WishlistFolderResponseDto> getWishlistFolders(Long memberId) {
        return wishlistFolderRepository.findAllByMember_IdOrderByDefaultFolderDescCreatedAsc(memberId)
                .stream()
                .map(folder -> {
                    long count = wishlistRepository.countWishlistByWishlistFolder_Id(folder.getId());
                    return mapToWishlistFolderResponseDto(folder, count);
                })
                .toList();
    }

    // 그룹 삭제(해당 그룹 관심상품 전부삭제)
    public ApiResponseDto removeWishlistFolder(Long memberId, Long wishlistFolderId) {
        WishlistFolder folder = wishlistFolderRepository.findByIdAndMember_Id(wishlistFolderId, memberId)
                .orElseThrow(() -> new EntityNotFoundException("그룹을 찾을 수 없습니다."));
        if (folder.isDefaultFolder()) {
            throw  new AccessDeniedException("기본 그룹은 삭제할 수 없습니다.");
        }
        // 관심상품 전부 삭제
        wishlistRepository.deleteAllByMember_IdAndWishlistFolder_Id(memberId, wishlistFolderId);
        // 엔티티 기반 삭제
        wishlistFolderRepository.delete(folder);

        return ApiResponseDto.builder()
                .success(true)
                .message("해당 그룹이 삭제되었습니다.")
                .build();
    }

    // 그룹 이름 수정
    public ApiResponseDto updateWishlistFolderName(Long memberId, Long wishlistFolderId, String folderName) {

        WishlistFolder folder = wishlistFolderRepository.findByIdAndMember_Id(wishlistFolderId, memberId)
                .orElseThrow(() -> new EntityNotFoundException("그룹을 찾을 수 없습니다."));
        if (wishlistFolderRepository.existsByMember_IdAndFolderName(memberId, folderName)) {
            throw  new DuplicatedException("이미 존재하는 그룹명입니다.");
        }

        folder.setFolderName(folderName);

        return ApiResponseDto.builder()
                .success(true)
                .message("그룹명 수정되었습니다.")
                .build();
    }

    private WishlistFolderResponseDto mapToWishlistFolderResponseDto(WishlistFolder folder, Long count) {
        return WishlistFolderResponseDto.builder()
                .folderId(folder.getId())
                .folderName(folder.getFolderName())
                .defaultFolder(folder.isDefaultFolder())
                .count(count)
                .build();
    }

    private WishToggleResponseDto mapToWishToggleResponseDto(boolean wished, String message) {
        return WishToggleResponseDto.builder()
                .wished(wished)
                .message(message)
                .build();
    }

    private WishlistItemResponseDto mapToWishlistItemResponseDto(Wishlist wishlist, Long wishlistFolderId) {
        Long productId = wishlist.getProduct().getId();

        return WishlistItemResponseDto.builder()
                .wishlistId(wishlist.getId())
                .productId(productId)
                .productName(wishlist.getProduct().getDisplayName())
                .price(wishlist.getProduct().getPrice())
                .mainImg(wishlist.getProduct().getMainImg())
                .moq(wishlist.getProduct().getMoq())
                .tag(wishlist.getProduct().getTag())
                .categoryName(wishlist.getProduct().getCategory().getCategoryName())
                .folderId(wishlistFolderId)
                .build();
    }












}
