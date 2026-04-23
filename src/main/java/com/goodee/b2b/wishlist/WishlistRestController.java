package com.goodee.b2b.wishlist;

import com.goodee.b2b.security.CustomUserDetails;
import com.goodee.b2b.utils.ApiResponseDto;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.List;


@RestController
@RequiredArgsConstructor
public class WishlistRestController {

    private final WishlistService wishlistService;

    /* ===== 마이페이지 그룹 목록 조회 ===== */
    @GetMapping("/api/wishlists/folders")
    public List<WishlistFolderResponseDto> getWishlistFolders(@AuthenticationPrincipal CustomUserDetails user) {
        return wishlistService.getWishlistFolders(user.getMemberId());
    }


    /* ===== 마이페이지 그룹 이름 수정 ===== */
    @PutMapping("/api/wishlists/folders/{folderId}")
    public ApiResponseDto renameWishlistFolder(@PathVariable("folderId") Long folderId,
                                          @Valid @RequestBody WishlistFolderRenameRequestDto request,
                                          @AuthenticationPrincipal CustomUserDetails user) {

       return wishlistService.updateWishlistFolderName(user.getMemberId(), folderId, request.getFolderName());
    }

    /* =====  마이페이지 해당그룹 및 전체 관심상품 삭제 ===== */
    @DeleteMapping("/api/wishlists/folders/{folderId}")
    public ApiResponseDto deleteWishlistFolder(@PathVariable("folderId") Long folderId,
                                          @AuthenticationPrincipal CustomUserDetails user) {
        return wishlistService.removeWishlistFolder(user.getMemberId(), folderId);
    }

    /* ===== 마이페이지 관심상품 목록 조회 ===== */
    @GetMapping("/api/wishlists/items")
    public List<WishlistItemResponseDto> getWishlistItems(
            @RequestParam Long folderId,
            @AuthenticationPrincipal CustomUserDetails user) {

        return wishlistService.getWishlistItems(user.getMemberId(), folderId);
    }

    /* ===== 마이페이지 관심상품 단건 삭제 ===== */
    @DeleteMapping("/api/wishlists/{wishlistId}")
    public ApiResponseDto deleteWishlistItem(@PathVariable("wishlistId") Long wishlistId,
                                                @AuthenticationPrincipal CustomUserDetails user) {
        return wishlistService.removeWishById(user.getMemberId(), wishlistId);
    }

    /* ===== 그룹 내 관심상품 전체 삭제 ===== */
    @DeleteMapping("/api/wishlists/items")
    public ApiResponseDto deleteAllWishByFolder(
            @RequestParam Long folderId,
            @AuthenticationPrincipal CustomUserDetails user) {
        return wishlistService.removeAllWishByFolder(user.getMemberId(), folderId);
    }

    /* ===== 마이페이지 선택 관심상품 그룹 이동 ===== */
    @PostMapping("/api/wishlists/move")
    public ApiResponseDto moveWishlistItems(@Valid @RequestBody WishlistMoveRequestDto request,
                                       @AuthenticationPrincipal CustomUserDetails user) {
        return wishlistService.moveWishlistItems(user.getMemberId(), request.getWishlistIds(), request.getTargetFolderId());
    }

    /* ===== 상품목록 관심상품 토글 등록 ===== */
    @PostMapping("/api/wishlists/products/{productId}")
    public WishToggleResponseDto createWish(@PathVariable("productId") Long productId,
                                            @RequestParam(value = "folderId", required = false) Long folderId,
                                            @AuthenticationPrincipal CustomUserDetails user) {
        return wishlistService.createWish(user.getMemberId(), productId, folderId);
    }

    /* ===== 상품목록 관심상품 삭제 ==== */
    @DeleteMapping("/api/wishlists/products/{productId}")
    public WishToggleResponseDto deleteWish(@PathVariable("productId") Long productId,
                                            @AuthenticationPrincipal CustomUserDetails user) {
        return wishlistService.removeWish(user.getMemberId(), productId);
    }

    /* ===== 그룹 생성 ===== */
    @PostMapping("/api/wishlists/folders")
    public ApiResponseDto createWishlistFolder(
            @Valid @RequestBody WishlistFolderCreateRequestDto request,
            @AuthenticationPrincipal CustomUserDetails user) {

        return wishlistService.createWishlistFolder(user.getMemberId(), request.getFolderName());
    }



}
