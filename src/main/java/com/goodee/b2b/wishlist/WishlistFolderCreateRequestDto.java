package com.goodee.b2b.wishlist;


import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class WishlistFolderCreateRequestDto {

    @NotBlank
    @Size(max = 50, message = "폴더명은 50자 이하로 입력해주세요.")
    private String folderName;
}
