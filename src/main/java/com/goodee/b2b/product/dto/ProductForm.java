package com.goodee.b2b.product.dto;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductForm {

    @Size(max = 50, message = "검색어는 50자 이하로 입력해주세요.")
    @Pattern(regexp = "^[a-zA-Z0-9가-힣\\[\\]\\s]*$", message = "특수문자는 입력할 수 없습니다.")
    private String name;
    private String displayName;
    private Integer price;
    private Long categoryId;
    private String tag;
    private Integer moq;
    private String nation;
    private Boolean isOption;

    // 광고 신청 여부 (기본값 false)
    @Builder.Default
    private Boolean isAd = false;

    // 노출 우선순위 (0=기본, 1=추천, 2=프리미엄, 기본값 0)
    @Builder.Default
    private Integer level = 0;

    // 수량별 단가 구간 목록
    @Builder.Default
    private List<QuantityPriceTierDto> quantityPriceTiers = new ArrayList<>();

    @Builder.Default
    private List<OptionGroupDto> optionGroups = new ArrayList<>();

    // 옵션 조합 (RED+S, RED+M ...)
    @Builder.Default
    private List<ProductOptionDto> options = new ArrayList<>();

    // 리팩토링 고민...
    // form submit 시 JSON 문자열로 넘어오는 필드
    private String quantityPriceTiersJson;
    private String optionsJson;
    private String optionGroupsJson;

    public void setName(String name) {
        this.displayName = name;
        this.name = (name != null) ? name.replaceAll("\\s+", "").toUpperCase() : null;
    }

    // 컨트롤러에서 바인딩 후 호출
    public void parseJson(ObjectMapper objectMapper) throws JsonProcessingException {
        if (quantityPriceTiersJson != null && !quantityPriceTiersJson.isBlank()) {
            this.quantityPriceTiers = objectMapper.readValue(
                    quantityPriceTiersJson,
                    new TypeReference<List<QuantityPriceTierDto>>() {
                    }
            );
        }
        // 추가
        if (optionGroupsJson != null && !optionGroupsJson.isBlank()) {
            this.optionGroups = objectMapper.readValue(
                    optionGroupsJson,
                    new TypeReference<List<OptionGroupDto>>() {
                    }
            );
        }
        if (optionsJson != null && !optionsJson.isBlank()) {
            this.options = objectMapper.readValue(
                    optionsJson,
                    new TypeReference<List<ProductOptionDto>>() {
                    }
            );
        }


    }
}