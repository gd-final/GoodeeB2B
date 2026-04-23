package com.goodee.b2b.wishlist;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WishlistFolderResponseDto {
    private Long folderId;
    private String folderName;
    private boolean defaultFolder;
    private Long count;
}