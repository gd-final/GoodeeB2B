package com.goodee.b2b.product.controller;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.goodee.b2b.member.Member;
import com.goodee.b2b.member.MemberRepository;
import com.goodee.b2b.member.MemberResponseDto;
import com.goodee.b2b.member.MemberService;
import com.goodee.b2b.utils.ApiResponseDto;
import com.goodee.b2b.category.CategoryService;
import com.goodee.b2b.product.dto.ProductForm;
import com.goodee.b2b.product.dto.ProductManagementListDto;
import com.goodee.b2b.product.dto.ProductManagementSearchDto;
import com.goodee.b2b.product.service.ProductService;
import com.goodee.b2b.security.CustomUserDetails;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Controller
@RequiredArgsConstructor
@RequestMapping("/mypage/products")
public class SellerProductController {

    private final ProductService productService;
    private final ObjectMapper objectMapper;
    private final CategoryService categoryService;
    private final MemberRepository memberRepository;
    private final MemberService memberService;

    @ModelAttribute
    public void addMember(@AuthenticationPrincipal CustomUserDetails user, Model model) {
        if (user == null) return;
        Member member = memberRepository.findByEmail(user.getUsername()).orElse(null);
        if (member == null) return;

        Set<String> auth = user.getAuthorities().stream()
                .map(a -> a.getAuthority())
                .collect(Collectors.toSet());

        MemberResponseDto dto = memberService.mappingFromMember(member);
        dto.setSeller(auth.contains("SELLER") || auth.contains("FULL_RIGHT"));
        dto.setBuyer(auth.contains("BUYER") || auth.contains("FULL_RIGHT"));
        dto.setAdmin(auth.contains("ADMIN"));
        model.addAttribute("member", dto);
    }

    // 내 상품 목록
    @GetMapping
    public String getMyProducts(@AuthenticationPrincipal CustomUserDetails user,
                                @ModelAttribute ProductManagementSearchDto searchDto,
                                Pageable pageable,
                                Model model) {
        Page<ProductManagementListDto> products = productService.getMyProducts(
                user.getMemberId(), searchDto, pageable);
        model.addAttribute("products", products);
        model.addAttribute("page", products);
        model.addAttribute("searchDto", searchDto);
        model.addAttribute("categories", categoryService.getAllCategories());
        model.addAttribute("statusCounts", productService.getStatusCounts(user.getMemberId()));
        return "mypage/product/registered-product-list";
    }

    // 상품 등록 폼
    @GetMapping("/new")
    public String getCreateForm(@AuthenticationPrincipal CustomUserDetails user, Model model) {
        model.addAttribute("formData", productService.getCreateFormData());
        return "mypage/product/product-register";
    }

    // 상품 상세
    @GetMapping("/{productId}")
    public String getProductDetail(@PathVariable Long productId,
                                   @AuthenticationPrincipal CustomUserDetails user,
                                   Model model) {
        model.addAttribute("product",
                productService.getProductDetail(productId, user.getMemberId()));
        return "mypage/product/registered-product-detail";
    }

    // 상품 수정 폼
    @GetMapping("/{productId}/edit")
    public String getEditForm(@PathVariable Long productId,
                              @AuthenticationPrincipal CustomUserDetails user,
                              Model model) {
        // ProductNotFoundException 발생 시 GlobalExceptionHandler → JSON 응답
        model.addAttribute("formData",
                productService.getEditFormData(productId, user.getMemberId()));
        return "mypage/product/product-edit";
    }

    // 상품 등록
    @PostMapping
    @ResponseBody
    public ResponseEntity<ApiResponseDto> createProduct(
            @Valid @ModelAttribute ProductForm form,
            @RequestParam("mainImgs") List<MultipartFile> mainImgs,
            @RequestParam(value = "detailImgs", required = false) List<MultipartFile> detailImgs,
            @RequestParam(value = "productFiles", required = false) List<MultipartFile> productFiles,
            @AuthenticationPrincipal CustomUserDetails user) throws JsonProcessingException {

        form.parseJson(objectMapper);
        productService.createProduct(user.getMemberId(), form, mainImgs, detailImgs, productFiles);

        return ResponseEntity.ok(ApiResponseDto.builder()
                .success(true)
                .message("상품이 등록되었습니다.")
                .build());
    }

    // 상품 수정
    @PostMapping("/{productId}/edit")
    @ResponseBody
    public ResponseEntity<ApiResponseDto> updateProduct(
            @PathVariable Long productId,
            @ModelAttribute ProductForm form,
            @RequestParam(value = "mainImgs", required = false) List<MultipartFile> mainImgs,
            @RequestParam(value = "detailImgs", required = false) List<MultipartFile> detailImgs,
            @RequestParam(value = "productFiles", required = false) List<MultipartFile> productFiles,
            @RequestParam(value = "deleteFileIds", required = false) List<Long> deleteFileIds,
            @AuthenticationPrincipal CustomUserDetails user) throws JsonProcessingException {

        form.parseJson(objectMapper);
        productService.updateProduct(productId, user.getMemberId(), form,
                mainImgs, detailImgs, productFiles, deleteFileIds);

        return ResponseEntity.ok(ApiResponseDto.builder()
                .success(true)
                .message("상품이 수정되었습니다.")
                .build());
    }

    /* ════════════════════════════════════════
       POST — 리다이렉트 유지 (페이지 이동이 자연스러운 것들)
       예외는 GlobalExceptionHandler가 자동 처리
       ════════════════════════════════════════ */

    // 판매 중지
    @PostMapping("/{productId}/suspend")
    public String suspendProduct(@PathVariable Long productId,
                                 @RequestParam String reason,
                                 @AuthenticationPrincipal CustomUserDetails user,
                                 RedirectAttributes redirectAttributes) {
        productService.suspendProduct(productId, user.getMemberId(), reason);
        redirectAttributes.addFlashAttribute("message", "판매가 중지되었습니다.");
        return "redirect:/mypage/products/{productId}";
    }

    // 판매 재개
    @PostMapping("/{productId}/resume")
    public String resumeProduct(@PathVariable Long productId,
                                @AuthenticationPrincipal CustomUserDetails user,
                                RedirectAttributes redirectAttributes) {
        productService.resumeProduct(productId, user.getMemberId());
        redirectAttributes.addFlashAttribute("message", "판매가 재개되었습니다.");
        return "redirect:/mypage/products/{productId}";
    }

    // 상품 삭제
    @PostMapping("/{productId}/delete")
    public String deleteProduct(@PathVariable Long productId,
                                @RequestParam String reason,
                                @AuthenticationPrincipal CustomUserDetails user,
                                RedirectAttributes redirectAttributes) {
        productService.deleteProduct(productId, user.getMemberId(), reason);
        redirectAttributes.addFlashAttribute("message", "상품이 삭제되었습니다.");
        return "redirect:/mypage/products";
    }


    // 옵션 활성화/비활성화
    @PostMapping("/{productId}/options/{optionId}/availability")
    @ResponseBody
    public ResponseEntity<ApiResponseDto> updateOptionAvailability(
            @PathVariable Long productId,
            @PathVariable Long optionId,
            @RequestParam Boolean isAvailable,
            @AuthenticationPrincipal CustomUserDetails user) {

        productService.updateOptionAvailability(productId, user.getMemberId(), optionId, isAvailable);
        return ResponseEntity.ok(ApiResponseDto.builder()
                .success(true)
                .message("옵션 상태가 변경되었습니다.")
                .build());
    }

    // 그룹 단위 비활성화
    @PostMapping("/{productId}/option-groups/{groupId}/availability")
    @ResponseBody
    public ResponseEntity<ApiResponseDto> updateOptionGroupAvailability(
            @PathVariable Long productId,
            @PathVariable Long groupId,
            @RequestParam Boolean isAvailable,
            @AuthenticationPrincipal CustomUserDetails user) {

        productService.updateOptionGroupAvailability(productId, user.getMemberId(), groupId, isAvailable);
        return ResponseEntity.ok(ApiResponseDto.builder()
                .success(true)
                .message("옵션 그룹 상태가 변경되었습니다.")
                .build());
    }

    // 값 단위 비활성화
    @PostMapping("/{productId}/option-values/{valueId}/availability")
    @ResponseBody
    public ResponseEntity<ApiResponseDto> updateOptionValueAvailability(
            @PathVariable Long productId,
            @PathVariable Long valueId,
            @RequestParam Boolean isAvailable,
            @AuthenticationPrincipal CustomUserDetails user) {

        productService.updateOptionValueAvailability(productId, user.getMemberId(), valueId, isAvailable);
        return ResponseEntity.ok(ApiResponseDto.builder()
                .success(true)
                .message("옵션 값 상태가 변경되었습니다.")
                .build());
    }
}