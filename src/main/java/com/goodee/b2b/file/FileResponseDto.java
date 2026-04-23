package com.goodee.b2b.file;


import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class FileResponseDto {

    private Long id;
    private String originalName;
    private Double displayFileSize;
    private String fileExt;

    private String filePath;
    private String uuidName;



}
