package com.goodee.b2b.banner;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.List;

@Getter
@NoArgsConstructor
public class BannerDeleteListRequestDto {
    @NotEmpty(message = "삭제할 배너를 선택해주세요.")
    private List<
                @NotNull(message = "배너 ID는 필수입니다.")
                @Positive(message = "배너 ID는 올바르지 않습니다.")
                        Long> bannerIds;

}
