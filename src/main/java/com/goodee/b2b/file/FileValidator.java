package com.goodee.b2b.file;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Component
@RequiredArgsConstructor
public class FileValidator {
    private final FilePathProperties pathProps;

    // 파일 허용 확장자 = 상수 ALLOWED_EXTENSIONS에 불변리스트 List.of 넣기
    private static final List<String> ALLOWED_EXTENSIONS=
            // pptx,txt확인용으로 임시 삽입
            List.of("jpg", "jpeg", "png", "pdf", "xlsx", "docx", "pptx", "txt");

    public void validate(List<MultipartFile> files) {

        // 수량 체크
        if (files.size()>20) {
            throw new IllegalArgumentException("파일은 한번에 최대 20개까지만 가능합니다.");
        }

        // 전체 파일 크기 체크
        long totalSize = files.stream()
                .mapToLong(file -> file.getSize())
                .sum();
        if (totalSize> pathProps.getMaxRequestSize()) {
            throw new IllegalArgumentException("전체 파일 크기가 100MB를 초과합니다.");
        }

        // 개별 파일 크기,확장자 체크
        for (MultipartFile file : files) {
            if (file.getSize() > pathProps.getMaxFileSize()) {
                throw new IllegalArgumentException("파일 하나의 최대 크기가 10MB를 초과합니다. 파일명:" + file.getOriginalFilename());
            }

            // 원본파일명 확장자 불러오기 -> 상수에 포함된 지정 확장자 일치 확인
            if (!ALLOWED_EXTENSIONS.contains(getExt(file))) {
                throw new IllegalArgumentException("허용되지 않는 확장자입니다. 파일명:" + file.getOriginalFilename());
            }
        }


    }
    private String getExt(MultipartFile file) {
        String originalName = file.getOriginalFilename();
        if (originalName == null || !originalName.contains(".")) {
            throw new IllegalArgumentException("파일 확장자가 없습니다.");
        }

        return originalName.substring(originalName.lastIndexOf(".")+1)
                .toLowerCase();
    }






}
