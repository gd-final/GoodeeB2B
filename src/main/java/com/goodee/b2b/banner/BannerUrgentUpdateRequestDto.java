package com.goodee.b2b.banner;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;


@Getter
@NoArgsConstructor
public class BannerUrgentUpdateRequestDto {

    @NotBlank(message = "입력값이 올바르지 않습니다.")
    @Pattern(regexp = "ACTIVE|STOPPED|EXPIRED|PENDING", message = "입력값이 올바르지 않습니다.")
    private String state;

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
    @FutureOrPresent(message = "시작일은 오늘 이전으로 선택할 수 없습니다.")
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
