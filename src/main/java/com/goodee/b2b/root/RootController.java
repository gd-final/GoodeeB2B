package com.goodee.b2b.root;

import com.goodee.b2b.banner.BannerActiveResponseDto;
import com.goodee.b2b.banner.BannerService;
import com.goodee.b2b.product.dto.HomeProductListDto;
import com.goodee.b2b.product.service.HomeProductService;
import com.goodee.b2b.security.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.Set;

@Controller
@RequiredArgsConstructor
public class RootController {

    private static final Set<String> HOME_CATEGORY_CODES = Set.of("10", "20", "30", "40", "50");

    private final BannerService bannerService;
    private final HomeProductService homeProductService;

    @GetMapping("/test")
    public String getRoot() {
        return "test";
    }

    //임시용
    @GetMapping("/")
    public String root(@RequestParam(required = false) String message,
                       @RequestParam(required = false) String error,
                       RedirectAttributes redirectAttributes) { // RedirectAttributes 사용
        if(error != null && message != null && !message.isBlank()){
            redirectAttributes.addFlashAttribute("errorMessage", message); // FlashAttribute는 세션에 일시 저장 후 리다이렉트 시 전달됨
        }
        return "redirect:/index"; // forward 대신 redirect 사용
    }

    @GetMapping("/index")
    public String index(Model model,
                        @AuthenticationPrincipal CustomUserDetails user) {
        Long memberId = user != null ? user.getMemberId() : null;
        Integer discountRate = homeProductService.getHomeDiscountRate(memberId);
        List<BannerActiveResponseDto> banners = bannerService.getCachedActiveBanners();
        List<HomeProductListDto> homeProducts = homeProductService.getCachedHomeProducts();
        List<HomeProductListDto> homeBestProducts = homeProductService.getCachedHomeBestProducts();
        List<HomeProductListDto> homeMonthlyPopularProducts = homeProductService.getCachedHomeMonthlyPopularProducts();

        model.addAttribute("banners", banners);
        model.addAttribute("homeProducts", homeProducts);
        model.addAttribute("homeBestProducts", homeBestProducts);
        model.addAttribute("homeMonthlyPopularProducts", homeMonthlyPopularProducts);
        model.addAttribute("discountRate", discountRate);
        return "index";
    }

    @GetMapping("/api/index/home-products")
    @ResponseBody
    public List<HomeProductListDto> getHomeProducts(
            @RequestParam(value = "categoryCode", required = false) String categoryCode) {
        if (categoryCode == null || categoryCode.isBlank()) {
            return homeProductService.getCachedHomeProducts();
        }

        if (!HOME_CATEGORY_CODES.contains(categoryCode)) {
            return List.of();
        }

        return homeProductService.getCachedHomeProductsByCategoryCode(categoryCode);
    }
}
