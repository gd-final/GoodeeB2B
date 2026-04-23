package com.goodee.b2b.wishlist;


import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import java.util.List;

@Getter
@NoArgsConstructor
public class WishlistMoveRequestDto {

    @NotEmpty(message = "관심상품이 선택되지 않았습니다.")
    private List<Long> wishlistIds;

    @NotNull(message = "그룹이 선택되지 않았습니다.")
    private Long targetFolderId;
}
