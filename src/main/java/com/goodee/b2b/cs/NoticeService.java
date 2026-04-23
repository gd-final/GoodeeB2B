package com.goodee.b2b.cs;

import com.goodee.b2b.file.FileResponseDto;
import com.goodee.b2b.file.FileService;
import com.goodee.b2b.file.FileUpload;
import com.goodee.b2b.file.FileUploadRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class NoticeService {
    private final NoticeRepository noticeRepository;
    private final FileUploadRepository fileUploadRepository;
    private final FileService fileService;

    public Page<NoticeListDto> findNotice(String tag, String searchType, String keyword, Pageable pageable) {
        return noticeRepository.findNotice(tag, searchType, keyword, pageable)
                .map(n -> NoticeListDto.builder()
                        .noticeId(n.getNoticeId())
                        .title(n.getTitle())
                        .tag(n.getTag())
                        .createdAt(n.getCreatedAt())
                        .updatedAt(n.getUpdatedAt())
                        .isImportant(n.getIsImportant())
                        .build());
    }

    public NoticeDto findById(Long id) {
        return noticeRepository.findById(id)
                .filter(n -> !Boolean.TRUE.equals(n.getIsDeleted()))
                .map(n -> NoticeDto.builder()
                        .noticeId(n.getNoticeId())
                        .memberId(n.getMemberId())
                        .title(n.getTitle())
                        .content(n.getContent())
                        .tag(n.getTag())
                        .createdAt(n.getCreatedAt())
                        .updatedAt(n.getUpdatedAt())
                        .isImportant(n.getIsImportant())
                        .build())
                .orElse(null);
    }

    public NoticeDto findPrev(Long id) {
        return noticeRepository
                .findFirstByNoticeIdLessThanAndIsDeletedFalseOrderByNoticeIdDesc(id)
                .map(n -> NoticeDto.builder()
                        .noticeId(n.getNoticeId())
                        .title(n.getTitle())
                        .build())
                .orElse(null);
    }

    public NoticeDto findNext(Long id) {
        return noticeRepository
                .findFirstByNoticeIdGreaterThanAndIsDeletedFalseOrderByNoticeIdAsc(id)
                .map(n -> NoticeDto.builder()
                        .noticeId(n.getNoticeId())
                        .title(n.getTitle())
                        .build())
                .orElse(null);
    }

    public void writeNotice(NoticeDto dto, Long memberId, List<MultipartFile> attachments) {
        Notice notice = Notice.builder()
                .memberId(memberId)
                .title(dto.getTitle())
                .content(dto.getContent())
                .tag(dto.getTag())
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .isDeleted(false)
                .isImportant(dto.getIsImportant() != null && dto.getIsImportant())
                .build();

        noticeRepository.save(notice);
        saveAttachments(notice.getNoticeId(), attachments);
    }

    public void update(NoticeDto dto, List<MultipartFile> attachments) {
        Notice notice = noticeRepository.findById(dto.getNoticeId())
                .orElseThrow(() -> new RuntimeException("공지 없음"));

        notice.setTitle(dto.getTitle());
        notice.setContent(dto.getContent());
        notice.setTag(dto.getTag());
        notice.setUpdatedAt(LocalDateTime.now());
        notice.setIsImportant(Boolean.TRUE.equals(dto.getIsImportant()));

        noticeRepository.save(notice);
        deleteAttachments(notice.getNoticeId(), dto.getDeleteFileIds());
        saveAttachments(notice.getNoticeId(), attachments);
    }

    public void delete(Long id) {
        Notice notice = noticeRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("공지 없음"));

        notice.setIsDeleted(true);
        noticeRepository.save(notice);
    }

    public List<FileUpload> getAttachments(Long noticeId) {
        return fileUploadRepository.findByDomainTypeAndDomainIdAndIsDeletedFalse("NOTICE", noticeId);
    }

    public List<FileResponseDto> getAttachmentDtos(Long noticeId) {
        return getAttachments(noticeId).stream()
                .map(fileService::mapToFileResponseDto)
                .toList();
    }

    public void deleteAttachment(Long noticeId, Long fileId) {
        FileUpload file = fileUploadRepository.findById(fileId)
                .orElseThrow(() -> new RuntimeException("첨부파일 없음"));

        if (!"NOTICE".equals(file.getDomainType()) || !noticeId.equals(file.getDomainId())) {
            throw new RuntimeException("잘못된 첨부파일 요청");
        }

        file.setIsDeleted(true);
        fileUploadRepository.save(file);
    }

    private void deleteAttachments(Long noticeId, List<Long> fileIds) {
        if (fileIds == null || fileIds.isEmpty()) {
            return;
        }

        fileIds.forEach(fileId -> deleteAttachment(noticeId, fileId));
    }

    private void saveAttachments(Long noticeId, List<MultipartFile> attachments) {
        if (attachments == null) {
            return;
        }

        List<MultipartFile> validFiles = attachments.stream()
                .filter(file -> file != null && !file.isEmpty())
                .toList();

        if (validFiles.isEmpty()) {
            return;
        }

        List<String> savedPaths = fileService.saveFiles(validFiles, "NOTICE", null);
        fileService.saveFilesToDb(validFiles, savedPaths, "NOTICE", noticeId, null);
    }
}
