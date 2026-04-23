package com.goodee.b2b.estimate;

import com.goodee.b2b.product.dto.ProductManagementListDto;
import com.goodee.b2b.product.dto.ProductManagementSearchDto;
import com.goodee.b2b.security.CustomUserDetails;
import com.goodee.b2b.utils.ApiResponseDto;
import com.goodee.b2b.utils.exception.exs.AccessDeniedException;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
public class RestEstimateController {
    private final EstimateService estimateService;

    // 견적서 생성 요청
    @PostMapping("/api/quote/request")
    public ApiResponseDto createEstimate(@Valid @RequestBody EstimateDto estimateDto,
                                         @AuthenticationPrincipal CustomUserDetails user) {

        return estimateService.createEstimate(estimateDto, user.getUsername());
    }


}
