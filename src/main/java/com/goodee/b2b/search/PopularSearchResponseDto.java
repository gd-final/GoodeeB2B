package com.goodee.b2b.search;


import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class PopularSearchResponseDto {
    private String keyword;
    private String trend;
    private Long count;
    private Long searchCount;
}
