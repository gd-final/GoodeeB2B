package com.goodee.b2b.product.controller;


import com.goodee.b2b.cart.CartService;
import com.goodee.b2b.cart.MemberModalDto;
import com.goodee.b2b.category.CategoryService;
import com.goodee.b2b.product.dto.ProductDto;
import com.goodee.b2b.product.dto.ProductListDto;
import com.goodee.b2b.product.dto.ProductSearchDto;
import com.goodee.b2b.product.service.HomeProductService;
import com.goodee.b2b.product.service.ProductService;
import com.goodee.b2b.search.SearchLogService;
import com.goodee.b2b.security.CustomUserDetails;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Controller
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;
    private final CategoryService categoryService;
    private final SearchLogService searchLogService;
    private final HomeProductService homeProductService;
    private final CartService cartService;

    @GetMapping("/products")
    public String getProductList (
            @ModelAttribute ProductSearchDto searchDto,
            @PageableDefault(page = 0, size = 20)Pageable pageable,
            Model model) {

        Page<ProductListDto> result = productService.searchProducts(searchDto, pageable);

        // Redis 집계 추가
        if (pageable.getPageNumber() == 0
                && searchDto.getKeyword() != null
                && !searchDto.getKeyword().isBlank()) {
            searchLogService.recordProductSearch(searchDto.getKeyword(), result.getTotalElements());
        }


        model.addAttribute("page", result);
        model.addAttribute("searchDto", searchDto);
        model.addAttribute("categories", categoryService.getCategories());
        return "product/product-list";

    }


    @GetMapping("/products/{productId}")
    public String getProductDetail(@PathVariable("productId") Long id,
                                   Model model,
                                   @AuthenticationPrincipal CustomUserDetails user) {

        if (user != null) {
            MemberModalDto modal = cartService.memberModalDto(user.getMemberId());
            model.addAttribute("modal", modal);
        }
        model.addAttribute("product", productService.getProduct(id));



        return "product/product-detail";

    }

    @GetMapping("/products/ad")
    public String getProductAdList(Model model,
                                   @AuthenticationPrincipal CustomUserDetails user) {
        Long memberId = user != null ? user.getMemberId() : null;
        List<ProductListDto> products =  homeProductService.getAdProductsForPage(memberId, PageRequest.of(0, 100));
        model.addAttribute("products", products);


        return "product/product-ad";
    }

    @GetMapping("/products/popular-best")
    public String getProductPopularBestList(Model model,
                                            @AuthenticationPrincipal CustomUserDetails user) {
        Long memberId = user != null ? user.getMemberId() : null;
        List<ProductListDto> products =
                homeProductService.getMonthlyPopularProductsForPage(memberId, PageRequest.of(0, 100));
        model.addAttribute("products", products);
        return "product/product-popular-best";
    }

    @GetMapping("/products/best")
    public String getProductBestList(Model model,
                                     @AuthenticationPrincipal CustomUserDetails user) {
        Long memberId = user != null ? user.getMemberId() : null;

        List<ProductListDto> products =
                homeProductService.getBestProductsForPage(memberId, PageRequest.of(0, 100));

        model.addAttribute("products", products);
        return "product/product-best";
    }



}