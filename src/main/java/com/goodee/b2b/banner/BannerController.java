package com.goodee.b2b.banner;

import com.goodee.b2b.member.MemberRepository;
import com.goodee.b2b.security.CustomUserDetails;
import com.goodee.b2b.utils.ApiResponseDto;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Controller
@RequiredArgsConstructor
public class BannerController {
    private final MemberRepository memberRepository;
    private final BannerService bannerService;

    // 목록 조회 진입
    @GetMapping("/mypage/banners")
    public String getBanners(Model model,
                         @AuthenticationPrincipal CustomUserDetails user,
                         @RequestParam(value = "state", required = false) String state) {
        memberRepository.findById(user.getMemberId())
                .ifPresent(member -> model.addAttribute("member", member));
        List<BannerResponseDto> banners = bannerService.getBanners(state);

        model.addAttribute("banners", banners);
        return "admin-mypage/banner";
    }

    // 상세 조회 진입
    @GetMapping("/mypage/banners/{bannerId}")
    public String getBanner(Model model,
                            @AuthenticationPrincipal CustomUserDetails user,
                            @PathVariable("bannerId") Long bannerId) {
        memberRepository.findById(user.getMemberId())
                .ifPresent(member -> model.addAttribute("member", member));
        BannerResponseDto banner = bannerService.getBanner(bannerId);

        model.addAttribute("banner", banner);
        return "admin-mypage/banner-detail";
    }

    // 수정 진입
    @GetMapping("/mypage/banners/{bannerId}/edit")
    public String editBanner(Model model,
                             @AuthenticationPrincipal CustomUserDetails user,
                             @PathVariable("bannerId") Long bannerId) {
        memberRepository.findById(user.getMemberId())
                .ifPresent(member -> model.addAttribute("member", member));
        BannerResponseDto banner = bannerService.getBanner(bannerId);

        model.addAttribute("banner", banner);
        return "admin-mypage/banner-edit";
    }

    // 긴급 수정 진입
    @GetMapping("/mypage/banners/{bannerId}/urgent-edit")
    public String urgentEditBanner(Model model,
                             @AuthenticationPrincipal CustomUserDetails user,
                             @PathVariable("bannerId") Long bannerId) {
        memberRepository.findById(user.getMemberId())
                .ifPresent(member -> model.addAttribute("member", member));
        BannerResponseDto banner = bannerService.getBanner(bannerId);

        model.addAttribute("banner", banner);
        return "admin-mypage/banner-urgent-edit";
    }

    // 등록 진입
    @GetMapping("/mypage/banners/new")
    public String createBannerForm(Model model,
                                   @AuthenticationPrincipal CustomUserDetails user) {
        memberRepository.findById(user.getMemberId())
                .ifPresent(member -> model.addAttribute("member", member));
        return "admin-mypage/banner-form";
    }

    // 순서 관리 진입
    @GetMapping("/mypage/banners/order")
    public String getBannersByActive(Model model,
                                    @AuthenticationPrincipal CustomUserDetails user) {
        memberRepository.findById(user.getMemberId())
                .ifPresent(member -> model.addAttribute("member", member));
        List<BannerOrderResponseDto> banners = bannerService.getBannersByActive();
        model.addAttribute("banners", banners);
        return "admin-mypage/banner-order";
    }



    // 삭제페이지 진입
    @GetMapping("/mypage/banners/delete")
    public String getBannersByNotActive(Model model,
                                        @AuthenticationPrincipal CustomUserDetails user) {
        memberRepository.findById(user.getMemberId())
                .ifPresent(member -> model.addAttribute("member", member));
        List<BannerDeleteListResponseDto> banners = bannerService.getBannersByNotActive();

        model.addAttribute("banners", banners);
        return "admin-mypage/banner-delete";
    }


}
