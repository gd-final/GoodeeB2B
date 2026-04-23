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
public class BannerRestController {
    private final MemberRepository memberRepository;
    private final BannerService bannerService;

    // 배너 등록
    @PostMapping("/mypage/banners/new")
    @ResponseBody
    public ApiResponseDto createBanner(Model model,
                                       @AuthenticationPrincipal CustomUserDetails user,
                                       @Valid @RequestBody BannerCreateRequestDto request,
                                       BindingResult bindingResult) {

        if (bindingResult.hasErrors()) {
            String message = bindingResult.getFieldError() != null
                    ? bindingResult.getFieldError().getDefaultMessage()
                    : "입력값이 올바르지 않습니다.";

            return ApiResponseDto.builder()
                    .success(false)
                    .message(message)
                    .build();
        }

        return bannerService.createBanner(user.getMemberId(), request);
    }

    // 단건 수정
    @PutMapping(value = "/api/banners/{bannerId}/edit")
    @ResponseBody
    public ApiResponseDto updateBanner(Model model,
                                       @AuthenticationPrincipal CustomUserDetails user,
                                       @PathVariable("bannerId") Long bannerId,
                                       @Valid @RequestBody BannerUpdateRequestDto request,
                                       BindingResult bindingResult) {
        if (bindingResult.hasErrors()) {
            String message = bindingResult.getFieldError() != null
                    ? bindingResult.getFieldError().getDefaultMessage()
                    : "입력값이 올바르지 않습니다.";

            return ApiResponseDto.builder()
                    .success(false)
                    .message(message)
                    .build();
        }

         return bannerService.updateBanner(bannerId, request);
    }

    // 단건 긴급수정
    @PutMapping(value = "/api/banners/{bannerId}/urgent-edit")
    @ResponseBody
    public ApiResponseDto urgentUpdateBanner(Model model,
                                       @AuthenticationPrincipal CustomUserDetails user,
                                       @PathVariable("bannerId") Long bannerId,
                                       @Valid @RequestBody BannerUrgentUpdateRequestDto request,
                                       BindingResult bindingResult) {
        if (bindingResult.hasErrors()) {
            String message = bindingResult.getFieldError() != null
                    ? bindingResult.getFieldError().getDefaultMessage()
                    : "입력값이 올바르지 않습니다.";

            return ApiResponseDto.builder()
                    .success(false)
                    .message(message)
                    .build();
        }

        return bannerService.urgentUpdateBanner(bannerId, request);
    }

    // 배너 순서 수정
    @PatchMapping("/api/banners/order")
    @ResponseBody
    public ApiResponseDto updateBannerOrder(Model model,
                                           @AuthenticationPrincipal CustomUserDetails user,
                                           @Valid @RequestBody BannerOrderRequestDto request,
                                            BindingResult bindingResult) {
        if (bindingResult.hasErrors()) {
            String message = bindingResult.getFieldError() != null
                    ? bindingResult.getFieldError().getDefaultMessage()
                    : "입력값이 올바르지 않습니다.";

            return ApiResponseDto.builder()
                    .success(false)
                    .message(message)
                    .build();
        }

        return bannerService.updateBannerOrder(request);
    }

    // 배너 단건 삭제
    @DeleteMapping("/api/banners/{bannerId}")
    @ResponseBody
    public ApiResponseDto deleteBanner(Model model,
                                       @AuthenticationPrincipal CustomUserDetails user,
                                       @PathVariable("bannerId") Long bannerId) {


        return bannerService.deleteBanner(bannerId);
    }

    // 배너 다중 삭제
    @DeleteMapping("/api/banners/delete")
    @ResponseBody
    public ApiResponseDto deleteBanners(Model model,
                                       @AuthenticationPrincipal CustomUserDetails user,
                                       @Valid @RequestBody BannerDeleteListRequestDto request,
                                        BindingResult bindingResult) {

        if (bindingResult.hasErrors()) {
            String message = bindingResult.getFieldError() != null
                    ? bindingResult.getFieldError().getDefaultMessage()
                    : "입력값이 올바르지 않습니다.";

            return ApiResponseDto.builder()
                    .success(false)
                    .message(message)
                    .build();
        }
        return bannerService.deleteBanners(request.getBannerIds());
    }

    // 순서 관리 페이지용: ACTIVE만 sortNo asc
    @GetMapping("/api/banners/order")
    @ResponseBody
    public List<BannerOrderResponseDto> getBannersByActive() {
        return bannerService.getBannersByActive();
    }

    // 삭제 관리 페이지용: STOPPED, EXPIRED만
    @GetMapping("/api/banners/delete")
    @ResponseBody
    public List<BannerDeleteListResponseDto> getBannersByNotActive() {
        return bannerService.getBannersByNotActive();
    }


}
