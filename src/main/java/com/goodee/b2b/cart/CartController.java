package com.goodee.b2b.cart;


import com.goodee.b2b.member.BuyerGrade;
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
public class CartController {

    private final CartService cartService;
    private final ProductService productService;

    @GetMapping("mypage/cart")
    public String getCart(@AuthenticationPrincipal CustomUserDetails user,
                          Model model) {
        List<CartProductGroupResponseDto> cartGroups = cartService.getCartItems(user.getMemberId());
        List<ProductListDto> productGroups = productService.getAdProducts(user.getMemberId());

        MemberModalDto modal = cartService.memberModalDto(user.getMemberId());



        model.addAttribute("cartGroups", cartGroups);
        model.addAttribute("productGroups", productGroups);
        model.addAttribute("modal", modal);


        return "mypage/cart/mypage-cart";
    }


}
