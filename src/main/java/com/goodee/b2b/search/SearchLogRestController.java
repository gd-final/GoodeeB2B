package com.goodee.b2b.search;

import lombok.RequiredArgsConstructor;
import com.goodee.b2b.utils.ApiResponseDto;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/search")
@RequiredArgsConstructor
public class SearchLogRestController {

    private final SearchLogService searchLogService;

    @GetMapping("/popular/realtime")
    public ApiResponseDto getRealtimePopular() {
        return ApiResponseDto.builder()
                        .success(true)
                        .message("실시간 인기 검색어 조회 성공")
                        .data(searchLogService.getRealtimePopular())
                        .build();

    }

    @GetMapping("/popular/weekly")
    public ApiResponseDto getWeeklyPopularKeywords() {
        return ApiResponseDto.builder()
                        .success(true)
                        .message("주간 인기 검색어 조회 성공")
                        .data(searchLogService.getWeeklyPopularKeywords())
                        .build();
    }

}
