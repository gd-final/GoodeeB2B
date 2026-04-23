package com.goodee.b2b.product.controller;

import com.goodee.b2b.member.MemberRepository;
import com.goodee.b2b.member.MemberResponseDto;
import com.goodee.b2b.member.MemberService;
import com.goodee.b2b.utils.exception.exs.ProductException;
import com.goodee.b2b.utils.exception.exs.ProductNotFoundException;
import com.goodee.b2b.category.CategoryService;
import com.goodee.b2b.product.dto.ProductManagementListDto;
import com.goodee.b2b.product.dto.ProductManagementSearchDto;
import com.goodee.b2b.product.service.ProductService;
import com.goodee.b2b.security.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Set;
import java.util.stream.Collectors;

@Controller
@RequiredArgsConstructor
@RequestMapping("/admin/products")
public class AdminProductController {

    private final ProductService productService;
    private final CategoryService categoryService;
    private final MemberRepository memberRepository;
    private final MemberService memberService;

    @ModelAttribute
    public void addMember(@AuthenticationPrincipal CustomUserDetails user, Model model) {
        if (user == null) return;
        memberRepository.findByEmail(user.getUsername()).ifPresent(m -> {
            Set<String> auth = user.getAuthorities().stream()
                    .map(a -> a.getAuthority())
                    .collect(Collectors.toSet());
            MemberResponseDto dto = memberService.mappingFromMember(m);
            dto.setSeller(auth.contains("SELLER") || auth.contains("FULL_RIGHT"));
            dto.setBuyer(auth.contains("BUYER") || auth.contains("FULL_RIGHT"));
            dto.setAdmin(auth.contains("ADMIN"));
            model.addAttribute("member", dto);
        });
    }

    // 전체 상품 목록
    @GetMapping
    public String getAllProducts(@ModelAttribute ProductManagementSearchDto searchDto,
                                 Pageable pageable,
                                 Model model) {
        Page<ProductManagementListDto> products = productService.getAdminProducts(searchDto, pageable);
        model.addAttribute("products", products);
        model.addAttribute("page", products);
        model.addAttribute("searchDto", searchDto);
        model.addAttribute("categories", categoryService.getAllCategories());
        model.addAttribute("statusCounts", productService.getStatusCounts(null));
        return "admin/product/admin-product-list";
    }

    // 상품 상세
    @GetMapping("/{productId}")
    public String getProductDetail(@PathVariable Long productId, Model model) {
        try {
            model.addAttribute("product", productService.getAdminProductDetail(productId));
            return "admin/product/admin-product-detail";
        } catch (ProductNotFoundException e) {
            model.addAttribute("errorMessage", e.getMessage());
            return "redirect:/admin/products";
        }
    }

    // 승인
    @PostMapping("/{productId}/approve")
    public String approveProduct(@PathVariable Long productId,
                                 RedirectAttributes redirectAttributes) {
        try {
            productService.approveProduct(productId);
            redirectAttributes.addFlashAttribute("message", "상품이 승인되었습니다.");
        } catch (ProductException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/admin/products/{productId}";
    }

    // 반려
    @PostMapping("/{productId}/reject")
    public String rejectProduct(@PathVariable Long productId,
                                @RequestParam String reason,
                                RedirectAttributes redirectAttributes) {
        try {
            productService.rejectProduct(productId, reason);
            redirectAttributes.addFlashAttribute("message", "상품이 반려되었습니다.");
        } catch (ProductException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/admin/products/{productId}";
    }

    // 강제 판매 중지
    @PostMapping("/{productId}/suspend")
    public String forceSuspendProduct(@PathVariable Long productId,
                                      @RequestParam String reason,
                                      RedirectAttributes redirectAttributes) {
        try {
            productService.forceSuspendProduct(productId, reason);
            redirectAttributes.addFlashAttribute("message", "상품 판매가 강제 중지되었습니다.");
        } catch (ProductException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/admin/products/{productId}";
    }

    // 강제 중지 해제
    @PostMapping("/{productId}/resume")
    public String forceResumeProduct(@PathVariable Long productId,
                                     RedirectAttributes redirectAttributes) {
        try {
            productService.forceResumeProduct(productId);
            redirectAttributes.addFlashAttribute("message", "강제 중지가 해제되었습니다.");
        } catch (ProductException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/admin/products/{productId}";
    }

    // 강제 삭제
    @PostMapping("/{productId}/delete")
    public String forceDeleteProduct(@PathVariable Long productId,
                                     @RequestParam String reason,
                                     RedirectAttributes redirectAttributes) {
        try {
            productService.forceDeleteProduct(productId, reason);
            redirectAttributes.addFlashAttribute("message", "상품이 삭제되었습니다.");
            return "redirect:/admin/products";
        } catch (ProductException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
            return "redirect:/admin/products/{productId}";
        }
    }
}