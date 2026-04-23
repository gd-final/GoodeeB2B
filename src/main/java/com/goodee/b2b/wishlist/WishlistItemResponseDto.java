package com.goodee.b2b.wishlist;


import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WishlistItemResponseDto {

    private Long wishlistId;
    private Long productId;
    private String productName;
    private Integer price;
    private String mainImg;   // FileUpload에서 sortNo 0번 대표이미지
    private Integer moq;
    private String tag;

    private String categoryName;

    private Long folderId;

}
