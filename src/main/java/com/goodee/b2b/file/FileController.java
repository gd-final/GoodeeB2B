package com.goodee.b2b.file;

import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Set;

@RestController
@RequiredArgsConstructor
@RequestMapping("/files")
public class FileController {

    private final FileUploadRepository fileUploadRepository;
    private final FilePathProperties pathProps;

    // 비공개 파일 역할 목록 (권한 체크 대상)
    private static final Set<String> PRIVATE_ROLES = Set.of("file");

    @GetMapping("/{uuidName}")
    public ResponseEntity<InputStreamResource> serveFile(@PathVariable String uuidName) throws IOException {

        FileUpload file = fileUploadRepository.findByUuidNameAndIsDeletedFalse(uuidName)
                .orElseThrow(() -> new EntityNotFoundException("파일을 찾을 수 없습니다."));

        // 비공개 파일은 로그인 체크
        if (file.getFileRole() != null && PRIVATE_ROLES.contains(file.getFileRole())) {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth == null || !auth.isAuthenticated() || auth.getName().equals("anonymousUser")) {
                return ResponseEntity.status(401).build();
            }
        }

        // 실제 파일 경로 조합
//        String domainPath = pathProps.getDomainPath(file.getDomainType());
//        Path filePath = file.getFileRole() != null
//                ? Paths.get(domainPath, file.getFileRole(), file.getUuidName())
//                : Paths.get(domainPath, file.getUuidName());
//


        // 수정된 코드
        String domainPath = pathProps.getDomainPath(file.getDomainType());
        Path filePath;

        // file_path 컬럼이 있으면 그것을 우선 사용
        if (file.getFilePath() != null && !file.getFilePath().isEmpty()) {
            // file_path는 "seller/파일명" 형태이므로 properties의 상위 경로와 결합
            String basePath = domainPath.substring(0, domainPath.lastIndexOf('/'));
            filePath = Paths.get(basePath, file.getFilePath());
        } else {
            // 기존 로직 유지 (상품 파일 등)
            filePath = file.getFileRole() != null
                    ? Paths.get(domainPath, file.getFileRole(), file.getUuidName())
                    : Paths.get(domainPath, file.getUuidName());
        }

        if (!Files.exists(filePath)) {
            return ResponseEntity.notFound().build();
        }

        // 파일의 MIME 타입 감지 (없으면 application/octet-stream)
        String contentType = Files.probeContentType(filePath);
        if (contentType == null) contentType = MediaType.APPLICATION_OCTET_STREAM_VALUE;

        InputStream inputStream = Files.newInputStream(filePath);

        HttpHeaders headers = new HttpHeaders();
        // 이미지는 인라인, 그 외는 다운로드 - 원하면 나중에 다른 방식으로 수정
        if (contentType.startsWith("image/")) {
            headers.add(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + file.getOriginalName() + "\"");
        } else {
            headers.add(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + file.getOriginalName() + "\"");
        }

        return ResponseEntity.ok()
                .headers(headers)
                .contentType(MediaType.parseMediaType(contentType))
                .contentLength(Files.size(filePath))
                .body(new InputStreamResource(inputStream));
    }
}