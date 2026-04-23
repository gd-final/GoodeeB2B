package com.goodee.b2b.search;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WeeklyPopularSearchDto {

    private String keywordNormalized;
    private String displayKeyword;
    private Long totalCount;
    private Long totalZeroCount;

}
