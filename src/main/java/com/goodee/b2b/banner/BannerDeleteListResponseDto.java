package com.goodee.b2b.banner;


import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDate;


@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BannerDeleteListResponseDto {

    private Long id;

    private String title;

    private LocalDate startAt;

    private LocalDate endAt;

    private BannerState state;

    private Integer sortNo;


}
