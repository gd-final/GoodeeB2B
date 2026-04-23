package com.goodee.b2b.banner;


import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDate;
import java.time.LocalDateTime;


@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BannerResponseDto {

    private Long id;

    private String title;

    private String mainImg;

    private String linkUrl;

    private LocalDate startAt;

    private LocalDate endAt;

    private BannerState state;

    private Integer sortNo;

    private String description;

    private LocalDateTime created;

    private LocalDateTime updated;
}
