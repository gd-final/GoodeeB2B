package com.goodee.b2b.product.dto;

import com.goodee.b2b.product.ProductStatus;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ProductManagementSearchDto {

    @Size(max = 50, message = "검색어는 50자 이하로 입력해주세요.")
    @Pattern(regexp = "^[a-zA-Z0-9가-힣\\[\\]\\s]*$", message = "특수문자는 입력할 수 없습니다.")
    private String name;

    private ProductStatus productStatus;
    private Long categoryId;
    private Boolean isAd;
    private LocalDate createdAtFrom;
    private LocalDate createdAtTo;
    private String sellerName;  // 관리자 전용
    private String bizName; // 관리자 전용
    private String categoryName;

    public void setName(String name) {
        this.name = (name != null && !name.isBlank())
                ? name.replaceAll("\\s+", "").toUpperCase()
                : null;
    }

}