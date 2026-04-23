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


@Controller
@RequiredArgsConstructor
public class WishlistController {

    private final WishlistService wishlistService;

    /* ===== 마이페이지 관심상품 목록 이동===== */
    @GetMapping("/mypage/wishlist")
    public String wishlist(@AuthenticationPrincipal CustomUserDetails user, Model model) {
        Long memberId = user.getMemberId();
        List<WishlistFolderResponseDto> wishlistFolders = wishlistService.getWishlistFolders(memberId);

        if (wishlistFolders.isEmpty()) {
            wishlistService.createDefaultFolder(user.getMemberId());
        }

        Long selectedFolderId = wishlistFolders.get(0).getFolderId();
        List<WishlistItemResponseDto> wishlistItems = wishlistService.getWishlistItems(memberId, selectedFolderId);

        model.addAttribute("wishlistFolders", wishlistFolders);
        model.addAttribute("wishlistItems", wishlistItems);
        model.addAttribute("selectedFolderId", selectedFolderId);
        model.addAttribute("pageTitle", "관심상품");
        return "mypage/wishlist/mypage-wishlist";
    }



}
