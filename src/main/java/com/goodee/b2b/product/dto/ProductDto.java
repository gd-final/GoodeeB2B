package com.goodee.b2b.product.dto;

import com.goodee.b2b.category.CategoryResponseDto;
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
public class ProductDto {

    private Long id;
    private String name;
    private String displayName;
    private Integer price;
    private String tag;
    private Integer moq;
    private String nation;
    private Boolean isOption;
    private Boolean isAd;
    private Integer level;
    private Long salesCount;
    private Integer viewCount;
    private ProductStatus productStatus;
    private String rejectReason;
    private Long categoryId;
    private String categoryName;
    private String sellerName;

    private List<QuantityPriceTierDto> quantityPriceTiers;

    private List<FileResponseDto> mainImgs;
    private List<FileResponseDto> detailImgs;
    private List<FileResponseDto> productFiles;

    private String categoryCode;
    private List<CategoryResponseDto> categories;

    private List<ProductOptionDto> options;
    private List<OptionGroupDto> optionGroups;
    private List<GroupedHistoryDto> histories;

    private LocalDateTime created;
    private LocalDateTime updated;



}