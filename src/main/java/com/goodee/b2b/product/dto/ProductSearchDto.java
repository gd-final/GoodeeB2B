package com.goodee.b2b.product.dto;


import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ProductSearchDto {

    @Size(max = 50, message = "검색어는 최대 50자까지 입력 가능합니다.")
    @Pattern(regexp = "^[a-zA-Z0-9가-힣\\[\\]\\s]*$", message = "특수문자는 입력할 수 없습니다.")
    private String keyword;
    private String keywordType;

    private String categoryCode;

    @Max(value = 300000000, message = "가격은 최대 3억까지 입력 가능합니다.")
    @Min(value = 0, message = "가격은 0 이상 입력 가능합니다.")
    private Integer priceMin;

    @Max(value = 300000000, message = "가격은 최대 3억까지 입력 가능합니다.")
    @Min(value = 0, message = "가격은 0 이상 입력 가능합니다.")
    private Integer priceMax;

    @Max(value = 100000, message = "MOQ는 최대 10만까지 입력 가능합니다.")
    @Min(value = 0, message = "MOQ는 0 이상 입력 가능합니다.")
    private Integer moq;
    private String sort;

    private String nation;


    public void setKeyword(String keyword) {
        this.keyword = (keyword != null) ? keyword.replaceAll("\\s+", "").toUpperCase() : null;
    }

}
