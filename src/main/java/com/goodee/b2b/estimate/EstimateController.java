package com.goodee.b2b.estimate;

import com.goodee.b2b.product.dto.ProductManagementListDto;
import com.goodee.b2b.product.dto.ProductManagementSearchDto;
import com.goodee.b2b.security.CustomUserDetails;
import com.goodee.b2b.utils.exception.exs.AccessDeniedException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.bind.annotation.RequestBody;

@Controller
@RequiredArgsConstructor
public class EstimateController {
    private final EstimateService estimateService;

    // 구매자 견적서 리스트조회
    @GetMapping("mypage/quote/myQuotes")
    public String findMyEstimates(@AuthenticationPrincipal CustomUserDetails user,
                                  @ModelAttribute EstimateSearchDto searchDto,
                                  @RequestParam(defaultValue = "0") int page,
                                  Model model){
        boolean canView = user.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("BUYER")
                        || a.getAuthority().equals("FULL_RIGHT"));

        if(!canView){
            throw new AccessDeniedException("구매자권한이 있는 유저만이 접근가능합니다.");
        }



        Page<EstimateDto> estimatePage = estimateService.findMyEstimates(user.getUsername(), searchDto , page);

        model.addAttribute("page", estimatePage);
        model.addAttribute("estimates", estimatePage.getContent());
        model.addAttribute("currentPage", page);
        model.addAttribute("totalCount", estimatePage.getTotalElements());
        model.addAttribute("searchDto", searchDto);

            return "mypage/estimate/buyerEstimateList";

    }

    // 구매자 견적서 상세조회
    @GetMapping("/quote/myQuotes/{estimateId}")
    public ResponseEntity<?> findMyEstimateDetail(@PathVariable Long estimateId ,
                                                  @AuthenticationPrincipal CustomUserDetails user) {
            return ResponseEntity.ok(estimateService.findMyEstimateDetail(estimateId, user.getUsername()));
    }

    // 판매자 견적서 리스트조회
    @GetMapping({"/mypage/seller/quotes"})
    public String findSellerEstimateProducts(@AuthenticationPrincipal CustomUserDetails user,
                                             @ModelAttribute ProductManagementSearchDto searchDto,
                                             @RequestParam(defaultValue = "0") int page,
                                             Model model){
        boolean canView = user.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("SELLER")
                        || a.getAuthority().equals("FULL_RIGHT"));

        if(!canView){
            throw new AccessDeniedException("판매자권한이 있는 유저만이 접근가능합니다.");
        }

        Page<ProductManagementListDto> productPage = estimateService.findSellerEstimateProducts(user.getMemberId(), searchDto, page);

        model.addAttribute("products", productPage.getContent());
        model.addAttribute("page", productPage);
        model.addAttribute("currentPage", page);
        model.addAttribute("totalCount", productPage.getTotalElements());
        model.addAttribute("searchDto", searchDto);

        return "mypage/estimate/sellerEstimateList";
    }

    @GetMapping("/mypage/seller/quotes/{productId}")
    public String findSellerEstimateDetails(@PathVariable Long productId,
                                            @AuthenticationPrincipal CustomUserDetails user,
                                            @ModelAttribute EstimateSearchDto searchDto,
                                            @RequestParam(defaultValue = "0") int page,
                                            Model model){
        boolean canView = user.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("SELLER")
                        || a.getAuthority().equals("FULL_RIGHT"));

        if(!canView){
            throw new AccessDeniedException("견적서 조회 권한이 없습니다.");
        }

        Page<EstimateDto> estimatePage = estimateService.findSellerEstimates(user.getUsername(), productId, searchDto, page);
        Page<ProductManagementListDto> selectedProductPage = estimateService.findSellerEstimateProducts(user.getMemberId(), 0);

        ProductManagementListDto selectedProduct = selectedProductPage.getContent().stream()
                .filter(product -> product.getId().equals(productId))
                .findFirst()
                .orElse(null);

        model.addAttribute("page", estimatePage);
        model.addAttribute("estimates", estimatePage.getContent());
        model.addAttribute("currentPage", page);
        model.addAttribute("totalCount", estimatePage.getTotalElements());
        model.addAttribute("searchDto", searchDto);
        model.addAttribute("selectedProductId", productId);
        model.addAttribute("selectedProduct", selectedProduct);

        return "mypage/estimate/sellerEstimateList_detail";
    }

    // 판매자 견적서 상세조회
    @GetMapping("/quote/myQuotesBySeller/{estimateId}")
    public ResponseEntity<?> findSellerEstimateDetail(@PathVariable Long estimateId ,
                                                  @AuthenticationPrincipal CustomUserDetails user) {
            return ResponseEntity.ok(estimateService.findSellerEstimateDetail(estimateId, user.getUsername()));
    }

    @GetMapping("/quote/{estimateId}/request-history")
    public ResponseEntity<?> findRequestHistory(@PathVariable Long estimateId,
                                                @RequestParam String type,
                                                @AuthenticationPrincipal CustomUserDetails user) {

            String viewerRole = user.getAuthorities().stream()
                    .anyMatch(a -> a.getAuthority().equals("SELLER")) ? "SELLER" : "BUYER";

            return ResponseEntity.ok(
                    estimateService.findRequestHistories(estimateId, user.getUsername(), viewerRole, type)
            );
        }


//    // 견적서 요청
//    @PostMapping("/api/quote/request")
//    @ResponseBody
//    public ResponseEntity<?> createEstimate(@RequestBody EstimateDto estimateDto,
//                                            @AuthenticationPrincipal CustomUserDetails user) {
//        if(user == null){
//            throw new AccessDeniedException("인증된 사용자만이 견적서를 요청할 수 있습니다.");
//        }
//        Long estimateId = estimateService.createEstimate(estimateDto, user.getUsername());
//        return ResponseEntity.ok(estimateId);
//    }

    // 견적서 승인
    @PostMapping("/quote/{estimateId}/approve")
    public String approveEstimate(@PathVariable Long estimateId,
                                             @ModelAttribute EstimateDto estimateDto,
                                             @RequestParam String tel1,
                                             @RequestParam String tel2,
                                             @RequestParam String tel3,
                                             @RequestParam(required = false) Boolean multiDelivery,
                                             @AuthenticationPrincipal CustomUserDetails user) {
        estimateDto.setPhone(tel1 + "-" + tel2 + "-" + tel3);
        estimateDto.setMultiDelivery(multiDelivery);
        estimateService.approveEstimate(estimateId, estimateDto, user.getUsername());
        return "redirect:/mypage/seller/quotes/" + estimateDto.getProductId();
    }

    // 견적서 반려
    @PostMapping("/quote/{estimateId}/reject")
    public ResponseEntity<?> rejectEstimate(@PathVariable Long estimateId,
                                            @RequestParam String reason,
                                            @AuthenticationPrincipal CustomUserDetails user) {
        estimateService.rejectEstimate(estimateId, user.getUsername(), reason);
        return ResponseEntity.ok("견적서가 반려되었습니다");
    }

    // 견적서 제안
    @PostMapping("/quote/{estimateId}/propose")
    public ResponseEntity<?> proposeEstimate(@PathVariable Long estimateId,
                                             @AuthenticationPrincipal CustomUserDetails user,
                                             @RequestBody EstimateDto estimateDto) {
        if (user == null) {
            throw new AccessDeniedException("인증된 사용자만 제안할 수 있습니다.");
        }

        estimateService.proposeEstimate(estimateId, user.getUsername(), estimateDto);
        return ResponseEntity.ok().build();
    }

    // 구매자의 견적승인
    @PostMapping("/quote/{estimateId}/confirm")
    public ResponseEntity<?> confirmProposedEstimate(@PathVariable Long estimateId,
                                                     @AuthenticationPrincipal CustomUserDetails user) {
        estimateService.confirmProposedEstimate(estimateId, user.getUsername());
        return ResponseEntity.ok("제안 견적서가 승인되었습니다.");
    }

    // 구매자 견적서 재요청(반려당했을경우)
    @PostMapping("/quote/resubmit")
    public ResponseEntity<?> resubmitEstimate(@RequestBody EstimateDto estimateDto,
                                              @AuthenticationPrincipal CustomUserDetails user) {
        Long estimateId = estimateService.resubmitEstimate(estimateDto, user.getUsername());
        return ResponseEntity.ok(estimateId);
    }

    // 구매자 견적서 철회
    @PostMapping("/quote/{estimateId}/withdraw")
    public ResponseEntity<?> withdrawEstimate(@PathVariable Long estimateId,
                                              @AuthenticationPrincipal CustomUserDetails user) {
        estimateService.withdrawEstimate(estimateId, user.getUsername());
        return ResponseEntity.ok("견적서가 철회되었습니다.");
    }

}
