package com.goodee.b2b.product.controller;


import com.goodee.b2b.category.CategoryService;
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
public class ProductRestController {

    private final ProductService productService;
    private final CategoryService categoryService;
    private final SearchLogService searchLogService;
    private final HomeProductService homeProductService;


    @GetMapping("/api/products/filter")
    @ResponseBody
    public Page<ProductListDto> filterProductList (
            @Valid @ModelAttribute ProductSearchDto searchDto,
            @PageableDefault(page = 0, size = 20) Pageable pageabl) {

        return productService.searchProducts(searchDto, pageabl);

    }



    @GetMapping("/api/products/ad")
    @ResponseBody
    public List<ProductListDto> getProductAdListByCategory(
            @RequestParam(value = "categoryCode", required = false) String categoryCode,
            @AuthenticationPrincipal CustomUserDetails user) {

        Long memberId = user != null ? user.getMemberId() : null;

        if (categoryCode == null || categoryCode.isBlank() || "ALL".equalsIgnoreCase(categoryCode)) {
            return homeProductService.getAdProductsForPage(memberId, PageRequest.of(0, 100));
        }

        return homeProductService.getAdProductsForPageByCategoryCode(
                memberId, categoryCode, PageRequest.of(0, 100));
    }



}