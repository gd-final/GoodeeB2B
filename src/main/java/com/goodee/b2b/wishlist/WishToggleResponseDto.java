package com.goodee.b2b.wishlist;


import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WishToggleResponseDto {
    private boolean wished;
    private String message;

}
