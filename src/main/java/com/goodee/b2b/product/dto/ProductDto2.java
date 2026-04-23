package com.goodee.b2b.product.dto;

import com.goodee.b2b.file.FileResponseDto;
import com.goodee.b2b.product.ProductStatus;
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
public class ProductDto2 {
    // 나중에 수정용
    private Long id;
    private String name;
    private String tag;

    private Long categoryId;
    private String categoryName;
    private String categoryCode;

    private Long sellerId;
    private String sellerName;

    private Integer price;
    private Integer moq;
    private Long salesCount;
    private Integer viewCount;

    private Boolean isOption;
    private Boolean isAd;
    private Integer level;

    private String nation;
    private String quantityPriceTiers;

    private LocalDateTime created;
    private LocalDateTime updated;



}
