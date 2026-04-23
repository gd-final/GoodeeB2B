package com.goodee.b2b.cart;


import com.goodee.b2b.product.dto.ProductListDto;
import com.goodee.b2b.product.service.ProductService;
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
public class CartRestController {

    private final CartService cartService;
    private final ProductService productService;

    @PostMapping("/api/cart/items")
    @ResponseBody
    public ApiResponseDto addToCart(@Valid @RequestBody CartAddRequestDto dto,
                                    @AuthenticationPrincipal CustomUserDetails user) {
        return cartService.addToCart(user.getMemberId(), dto);
    }

    @GetMapping("/api/cart/count")
    @ResponseBody
    public int getCartCount(@AuthenticationPrincipal CustomUserDetails user) {
        return cartService.getCartItemCount(user.getMemberId());

    }

    @DeleteMapping("/api/cart/items")
    @ResponseBody
    public ApiResponseDto removeToCartItems(@Valid @RequestBody CartRemoveRequestDto request,
                                            @AuthenticationPrincipal CustomUserDetails user) {

        return cartService.deleteCartItems(user.getMemberId(), request.getCartItemIds());
    }

    @PatchMapping("/api/cart/items")
    @ResponseBody
    public void updateCartItems(@Valid @RequestBody CartItemUpdateRequestDto request,
                                @AuthenticationPrincipal CustomUserDetails user) {

        cartService.updateCartItems(user.getMemberId(), request.getCartItemId(), request.getQuantity());
    }


}
