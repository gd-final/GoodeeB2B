package com.goodee.b2b.product.dto;


import com.goodee.b2b.file.FileResponseDto;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductDetailDto {

    // 기본 식별
    private Long id;

    // 기본 정보
    private String name;
    private String tag;

    // 카테고리
    private Long categoryId;
    private String categoryName;
    private String categoryCode;

    // 판매자
    private Long sellerId;
    private String sellerName;

    // 가격 정보
    private Integer price;              // 원가/정가
    private Integer discountRate;       // 회원 등급 할인율
    private Integer discountedPrice;    // 할인 적용가

    // 주문/판매 정보
    private Integer moq;                // 최소 주문 수량
    private Long salesCount;            // 총 판매량
    private Integer viewCount;          // 조회수

    // 상품 정책/상태
    private Boolean isOption;
    private Boolean isAd;
    private Integer level;
    private String nation;
    private String productFile;
    private List<QuantityPriceTierDto> quantityPriceTiers;

    // 옵션
    private List<ProductDetailOptionGroupDto> optionGroups;
    private List<ProductDetailOptionCombinationDto> optionCombinations;

    // 화면용 상태
    private Boolean wished;             // 현재 로그인 사용자의 찜 여부

    // 시간
    private LocalDateTime created;
    private LocalDateTime updated;

    private List<FileResponseDto> mainImgs;
    private List<FileResponseDto> detailImgs;

    // 연관상품 리스트
    private List<ProductListDto> similarProducts;

}
