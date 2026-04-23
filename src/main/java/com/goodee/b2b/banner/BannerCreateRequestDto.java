package com.goodee.b2b.banner;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Getter
@NoArgsConstructor
public class BannerCreateRequestDto {

    @NotBlank(message = "배너 제목은 필수입니다.")
    @Size(max = 100, message = "배너 제목은 100자 이하입니다.")
    private String title;

    @NotBlank(message = "이미지 경로는 필수입니다.")
    @Size(max = 500, message = "이미지 URL은 500자 이하입니다.")
    private String mainImg;

    @NotBlank(message = "링크 URL은 필수입니다.")
    @Size(max = 500, message = "링크 URL은 500자 이하입니다.")
    private String linkUrl;

    @NotNull(message = "시작일은 필수입니다.")
    @Future(message = "시작일은 내일부터 선택할 수 있습니다.")
    private LocalDate startAt;

    @NotNull(message = "종료일은 필수입니다.")
    private LocalDate endAt;

    @Size(max = 500, message = "설명은 500자 이하입니다.")
    private String description;

    // 👉 날짜 유효성 검증
    @AssertTrue(message = "종료일은 시작일보다 빠를 수 없습니다.")
    public boolean isValidPeriod() {
        if (startAt == null || endAt == null) return true;
        return !endAt.isBefore(startAt);
    }

}
