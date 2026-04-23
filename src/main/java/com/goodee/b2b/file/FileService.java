package com.goodee.b2b.file;


import com.goodee.b2b.security.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class FileService {
    private final FilePathProperties pathProps;
    private final FileValidator fileValidator;
    private final FileUploadRepository fileUploadRepository;

    // 파일 저장 DB INSERT X -> 경로 리스트 반환
    // 저장 실패시 바로 삭제
    public List<String> saveFiles(List<MultipartFile> files, String domainType, String fileRole) {

        // 파일검증
        fileValidator.validate(files);
        List<String> savedPaths = new ArrayList<>();

        for (MultipartFile file : files) {
            // 확장자 변수 저장
            String ext = getExt(file);

            // now 년월일시간분 12자리 생성
            String timestamp = LocalDateTime.now()
                    .format(DateTimeFormatter
                            .ofPattern("yyyyMMddHHmm"));
            // uuid 하이픈 제거 앞에서부터 12자리 생성
            String uuid = UUID.randomUUID()
                    .toString()
                    .replace("-", "")
                    .substring(0, 12);

            // 저장파일명
            String uuidName = timestamp + "_" + uuid + "." + ext;

            // 저장 파일 경로
            Path targetPath = (fileRole != null)
                    ? Paths.get(pathProps.getDomainPath(domainType), fileRole, uuidName)
                    : Paths.get(pathProps.getDomainPath(domainType), uuidName);


            try {
                // 타겟경로에 폴더 없으면 생성
                Files.createDirectories(targetPath.getParent());
                // 파일 저장
                file.transferTo(targetPath);
                // 파일 경로 리스트에 추가
                savedPaths.add(targetPath.toString());
            } catch (IOException e) {
                // 실패시 savedPaths리스트 경로 모든 파일 삭제
                deleteFiles(savedPaths);
                throw new RuntimeException("파일 저장 실패", e);
            }

        }

        return savedPaths;
    }

    // 파일 DB INSERT
    @Transactional
    public void saveFilesToDb(List<MultipartFile> files, List<String> savedPaths,
                              String domainType, Long domainId, String fileRole) {
        // 현재 로그인 사용자id
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String createdBy = null;
        if (authentication != null
                && authentication.getPrincipal() instanceof CustomUserDetails userDetails) {
            if (userDetails.getMemberId() != null) {
                createdBy = String.valueOf(userDetails.getMemberId());
            }
        }

        // 기존 파일의 최대 sortNo 조회 → 이어서 번호 매기기
        int nextSortNo = fileUploadRepository
                .findByDomainTypeAndDomainIdAndFileRoleAndIsDeletedFalse(domainType, domainId, fileRole)
                .stream()
                .mapToInt(FileUpload::getSortNo)
                .max()
                .orElse(-1) + 1;

        for (int i = 0; i < files.size(); i++) {
            MultipartFile file = files.get(i);
            String uuidName    = Paths.get(savedPaths.get(i)).getFileName().toString();

            fileUploadRepository.save(FileUpload.builder()
                    .domainType(domainType)
                    .domainId(domainId)
                    .originalName(file.getOriginalFilename())
                    .uuidName(uuidName)
                    .sortNo(nextSortNo + i)        // ← 이어서 매김
                    .fileSize(file.getSize())
                    .fileExt(getExt(file))
                    .fileRole(fileRole)
                    .filePath(fileRole != null
                            ? domainType.toLowerCase() + "/" + fileRole + "/" + uuidName
                            : domainType.toLowerCase() + "/" + uuidName)
                    .createdBy(createdBy)
                    .build());
        }
    }

    public void deleteFiles(List<String> paths) {
        paths.forEach(path -> {
            try {
                Files.deleteIfExists(Paths.get(path));
            } catch (IOException e) {
                log.warn("파일 삭제 실패: {}", path);
            }
        });
    }

    private String getExt(MultipartFile file) {
        String originalName = file.getOriginalFilename();
        if (originalName == null || !originalName.contains(".")) return "";
        return originalName.substring(originalName.lastIndexOf(".") + 1).toLowerCase();
    }

    public List<FileResponseDto> getFiles(String domainType, Long domainId, String fileRole) {
        List<FileUpload> files = fileUploadRepository.findByDomainTypeAndDomainIdAndFileRoleAndIsDeletedFalse(domainType, domainId, fileRole);
        return files.stream().map(file -> mapToFileResponseDto(file)).toList();
    }

    // 엔티티 응답용 Dto 변환
    public FileResponseDto mapToFileResponseDto(FileUpload file) {
        return FileResponseDto.builder()
                .id(file.getId())
                .originalName(file.getOriginalName())
                .displayFileSize(Math.round((file.getFileSize() / 1048576.0) * 100) / 100.0)
                .filePath("/" + file.getFilePath())
                .uuidName(file.getUuidName())
                .fileExt(file.getFileExt())
                .build();
    }


    @Transactional
    public void deleteFilesByIds(List<Long> fileIds) {
        if (fileIds == null || fileIds.isEmpty()) return;
        fileUploadRepository.softDeleteByIds(fileIds);
    }


}
