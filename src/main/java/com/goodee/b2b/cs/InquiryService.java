package com.goodee.b2b.cs;

import com.goodee.b2b.file.FileResponseDto;
import com.goodee.b2b.file.FileService;
import com.goodee.b2b.file.FileUpload;
import com.goodee.b2b.file.FileUploadRepository;
import com.goodee.b2b.member.Member;
import com.goodee.b2b.member.MemberRepository;
import com.goodee.b2b.sms.JavaMailService;
import com.goodee.b2b.utils.notification.NotificationResponseDto;
import com.goodee.b2b.utils.notification.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class InquiryService {
    private final InquiryRepository inquiryRepository;
    private final InquiryAnswerRepository inquiryAnswerRepository;
    private final MemberRepository memberRepository;
    private final FileService fileService;
    private final FileUploadRepository fileUploadRepository;
    private final JavaMailService javaMailService;
    // 마감 시간
    private static final long AUTO_CLOSE = 10L;
    private final NotificationService notificationService;

    // 유저 qna 목록
    public Page<InquiryDto> getUserList(Long memberId, String type, String status, String searchType, String keyword, int page) {
        Pageable pageable = PageRequest.of(page, 10);
        return inquiryRepository.findInquiryList(memberId, type, status, searchType, keyword, pageable)
                .map(inquiry -> {
                    closeIfExpired(inquiry);
                    return toDto(inquiry);
                });
    }

    // 관리자 qna 목록(전체 회원 글 조회)
    public Page<InquiryDto> getAdminList(String type, String status, String searchType, String keyword, int page) {
        Pageable pageable = PageRequest.of(page, 10);
        return inquiryRepository.findInquiryList(null, type, status, searchType, keyword, pageable)
                .map(inquiry -> {
                    closeIfExpired(inquiry);
                    return toDto(inquiry);
                });
    }

    // 유저 상세
    // 본인 글만 조회 가능
    public InquiryDto findUserInquiry(Long inquiryId, Long memberId) {
        return inquiryRepository.findById(inquiryId)
                .filter(inquiry -> inquiry.getMemberId().equals(memberId))
                .map(inquiry -> {
                    closeIfExpired(inquiry);
                    return toDto(inquiry);
                })
                .orElse(null);
    }

    // 관리자 상세
    // 전체 회원 글 조회 가능
    public InquiryDto findAnyInquiry(Long inquiryId) {
        return inquiryRepository.findById(inquiryId)
                .map(inquiry -> {
                    closeIfExpired(inquiry);
                    return toDto(inquiry);
                })
                .orElse(null);
    }

    // 문의글 작성
    // 새 글은 기본 상태를 PENDING으로 저장
    @Transactional
    public Long writeInquiry(InquiryDto dto, Long memberId, String defaultEmail, List<MultipartFile> attachments) {
        Inquiry inquiry = Inquiry.builder()
                .memberId(memberId)
                .productId(dto.getProductId())
                .type(InquiryTypeEnum.valueOf(dto.getType()))
                .title(dto.getTitle())
                .content(dto.getContent())
                .emailNotify(Boolean.TRUE.equals(dto.getEmailNotify()))
                .email(resolveEmail(dto.getEmail(), defaultEmail))
                .inquiryStatusEnum(InquiryStatusEnum.PENDING)
                .createdAt(LocalDateTime.now())
                .build();

        inquiryRepository.save(inquiry);

        // qna 첨부파일 저장
        // 기존 file 서비스는 그대로 두고 qna 서비스에서만 메타데이터를 따로 저장
        saveAttachments(inquiry.getInquiryId(), attachments, memberId);

        return inquiry.getInquiryId();
    }

    // 유저 문의글 수정
    // 답변완료 상태 글은 수정 불가
    public void updateUserInquiry(Long inquiryId, InquiryDto dto, Long memberId, String defaultEmail, List<MultipartFile> attachments) {
        Inquiry inquiry = inquiryRepository.findById(inquiryId)
                .filter(saved -> saved.getMemberId().equals(memberId))
                .orElseThrow(() -> new RuntimeException("문의가 없습니다."));

        if (inquiry.getInquiryStatusEnum() != InquiryStatusEnum.PENDING) {
            throw new IllegalStateException("대기 상태의 문의만 수정 가능합니다.");
        }

        inquiry.setType(InquiryTypeEnum.valueOf(dto.getType()));
        inquiry.setTitle(dto.getTitle());
        inquiry.setContent(dto.getContent());
        inquiry.setEmailNotify(Boolean.TRUE.equals(dto.getEmailNotify()));
        inquiry.setEmail(resolveEmail(dto.getEmail(), defaultEmail));

        inquiryRepository.save(inquiry);
        deleteAttachments(inquiry.getInquiryId(), dto.getDeleteFileIds());
        saveAttachments(inquiry.getInquiryId(), attachments, memberId);
    }

    // 유저 문의글 삭제
    public void deleteUserInquiry(Long inquiryId, Long memberId) {
        Inquiry inquiry = inquiryRepository.findById(inquiryId)
                .filter(saved -> saved.getMemberId().equals(memberId))
                .orElseThrow(() -> new RuntimeException("문의가 없습니다."));

        inquiryRepository.delete(inquiry);
    }

    // 유저 댓글 등록
    // 유저는 자기 문의글에만 댓글 작성 가능
    @Transactional
    public void addUserComment(Long inquiryId, String content, Long memberId) {
        Inquiry inquiry = inquiryRepository.findById(inquiryId)
                .filter(saved -> saved.getMemberId().equals(memberId))
                .orElseThrow(() -> new RuntimeException("문의가 없습니다."));

        if (inquiry.getInquiryStatusEnum() == InquiryStatusEnum.CLOSED) {
            throw new IllegalStateException("마감된 문의에는 댓글을 작성할 수 없습니다.");
        }

//        if (inquiry.getInquiryStatusEnum() != InquiryStatusEnum.REQUESTION) {
//            throw new IllegalStateException("재질문 상태에서만 추가 질문을 남길 수 있습니다.");
//        }

        addComment(inquiryId, content, memberId, false);
    }

    // 관리자 댓글 등록
    // 관리자 댓글이 달리면 문의 상태를 COMPLETED로 변경
    @Transactional
    public void addAdminAnswer(Long inquiryId, String content, Long adminMemberId) {
        inquiryRepository.findById(inquiryId)
                .orElseThrow(() -> new RuntimeException("문의가 없습니다."));

        addComment(inquiryId, content, adminMemberId, true);
    }

    // 댓글 목록 조회
    public List<InquiryAnswerDto> getAnswers(Long inquiryId) {
        return inquiryAnswerRepository.findByInquiryIdAndIsDeletedFalseOrderByCreatedAtAsc(inquiryId)
                .stream()
                .map(this::toAnswerDto)
                .toList();
    }

    // qna 첨부파일 1건 조회
    public List<FileUpload> getAttachments(Long inquiryId) {
        return fileUploadRepository.findByDomainTypeAndDomainIdAndIsDeletedFalse("QNA", inquiryId);
    }

    // qna 첨부파일 응답용 dto 변환
    public List<FileResponseDto> getAttachmentDtos(Long inquiryId) {
        return getAttachments(inquiryId).stream()
                .map(fileService::mapToFileResponseDto)
                .toList();
    }

    // 유저 댓글 수정
    // 본인 댓글만 수정 가능
    public void updateUserComment(Long inquiryId, Long commentId, String content, Long memberId) {
        inquiryRepository.findById(inquiryId)
                .filter(saved -> saved.getMemberId().equals(memberId))
                .orElseThrow(() -> new RuntimeException("문의가 없습니다."));

        InquiryAnswer answer = inquiryAnswerRepository.findById(commentId)
                .filter(saved -> !Boolean.TRUE.equals(saved.getIsDeleted()))
                .filter(saved -> saved.getInquiryId().equals(inquiryId))
                .filter(saved -> saved.getMemberId().equals(memberId))
                .orElseThrow(() -> new RuntimeException("댓글이 없습니다."));

        if (content == null || content.isBlank()) {
            throw new IllegalArgumentException("댓글 내용을 입력해 주세요.");
        }

        answer.setContent(content.trim());
        answer.setUpdatedAt(LocalDateTime.now());
        inquiryAnswerRepository.save(answer);
    }

    // 관리자 댓글 수정
    // 본인이 작성한 관리자 댓글만 수정 가능
    public void updateAdminComment(Long inquiryId, Long commentId, String content, Long memberId) {
        inquiryRepository.findById(inquiryId)
                .orElseThrow(() -> new RuntimeException("문의가 없습니다."));

        InquiryAnswer answer = inquiryAnswerRepository.findById(commentId)
                .filter(saved -> !Boolean.TRUE.equals(saved.getIsDeleted()))
                .filter(saved -> saved.getInquiryId().equals(inquiryId))
                .filter(saved -> saved.getMemberId().equals(memberId))
                .orElseThrow(() -> new RuntimeException("댓글이 없거나 수정 권한이 없습니다."));

        if (content == null || content.isBlank()) {
            throw new IllegalArgumentException("댓글 내용을 입력해 주세요.");
        }

        answer.setContent(content.trim());
        answer.setUpdatedAt(LocalDateTime.now());
        inquiryAnswerRepository.save(answer);
    }

    // 유저 댓글 삭제
    // 본인 댓글만 삭제 가능
    public void deleteUserComment(Long inquiryId, Long commentId, Long memberId) {
        inquiryRepository.findById(inquiryId)
                .filter(saved -> saved.getMemberId().equals(memberId))
                .orElseThrow(() -> new RuntimeException("문의가 없습니다."));

        InquiryAnswer answer = inquiryAnswerRepository.findById(commentId)
                .filter(saved -> !Boolean.TRUE.equals(saved.getIsDeleted()))
                .filter(saved -> saved.getInquiryId().equals(inquiryId))
                .filter(saved -> saved.getMemberId().equals(memberId))
                .orElseThrow(() -> new RuntimeException("댓글이 없습니다."));

        answer.setIsDeleted(true);
        answer.setUpdatedAt(LocalDateTime.now());
        inquiryAnswerRepository.save(answer);
    }

    // 관리자 댓글 삭제
    // 관리자는 유저 댓글 포함 전체 삭제 가능(수정은 불가)
    public void deleteAdminComment(Long inquiryId, Long commentId) {
        InquiryAnswer answer = inquiryAnswerRepository.findById(commentId)
                .filter(saved -> !Boolean.TRUE.equals(saved.getIsDeleted()))
                .filter(saved -> saved.getInquiryId().equals(inquiryId))
                .orElseThrow(() -> new RuntimeException("댓글이 없습니다."));

        answer.setIsDeleted(true);
        answer.setUpdatedAt(LocalDateTime.now());
        inquiryAnswerRepository.save(answer);
    }

    // 댓글 공통 저장
    // adminComment == true 일 때만 문의 상태를 COMPLETED로 변경
    private void addComment(Long inquiryId, String content, Long memberId, boolean adminComment) {
        if (content == null || content.isBlank()) {
            throw new IllegalArgumentException("댓글 내용을 입력해 주세요.");
        }

        Inquiry inquiry = inquiryRepository.findById(inquiryId)
                .orElseThrow(() -> new RuntimeException("문의가 없습니다."));



        InquiryAnswer answer = InquiryAnswer.builder()
                .inquiryId(inquiryId)
                .memberId(memberId)
                .content(content.trim())
                .createdAt(LocalDateTime.now())
                .updatedAt(null)
                .isDeleted(false)
                .build();

        inquiryAnswerRepository.save(answer);
        if (adminComment) {
            inquiry.setInquiryStatusEnum(InquiryStatusEnum.COMPLETED);

            // 첫 답글이면 첫 답변일 기록
            if(inquiry.getFirstAnswerAt() == null){
                inquiry.setFirstAnswerAt(LocalDateTime.now());
            }

            notifyInquiryAnswered(inquiry);

            // 이메일 알림설정이 true고 이메일이 null이 아니면
            if(Boolean.TRUE.equals(inquiry.getEmailNotify()) && inquiry.getEmail() != null && !inquiry.getEmail().isBlank()) {

                javaMailService.sendEmailAnsweredMail(
                        inquiry.getEmail(),
                        "질문하신 qna글에 답변이 등록되었습니다.",
                        inquiry.getInquiryId(),
                        inquiry.getTitle()
                );


            }

//            // 어드민이 댓글을 달고 첫 댓글일경우 localdatetime.now적용
//            if(inquiry.getFirstAnswerAt() == null){
//                inquiry.setFirstAnswerAt(LocalDateTime.now());
//            }
        }
    }

    // qna 첨부파일 저장
    // file 패키지 수정 없이 기존 FileService를 재사용
    private void deleteAttachments(Long inquiryId, List<Long> fileIds) {
        if (fileIds == null || fileIds.isEmpty()) {
            return;
        }

        fileIds.forEach(fileId -> {
            FileUpload file = fileUploadRepository.findById(fileId)
                    .orElseThrow(() -> new RuntimeException("泥⑤??뚯씪???놁뒿?덈떎."));

            if (!"QNA".equals(file.getDomainType()) || !inquiryId.equals(file.getDomainId())) {
                throw new RuntimeException("?섎せ??泥⑤??뚯씪 ?붿껌");
            }

            file.setIsDeleted(true);
            fileUploadRepository.save(file);
        });
    }

    private void saveAttachments(Long inquiryId, List<MultipartFile> attachments, Long memberId) {
        if (attachments == null) {
            return;
        }

        List<MultipartFile> validFiles = attachments.stream()
                .filter(file -> file != null && !file.isEmpty())
                .toList();

        if (validFiles.isEmpty()) {
            return;
        }

        long existingCount = fileUploadRepository.findByDomainTypeAndDomainIdAndIsDeletedFalse("QNA", inquiryId).size();
        if (existingCount + validFiles.size() > 3) {
            throw new IllegalArgumentException("QNA 첨부파일은 최대 3개까지 업로드할 수 있습니다.");
        }

        List<String> savedPaths = fileService.saveFiles(validFiles, "NOTICE", "qna");

        for (int i = 0; i < validFiles.size(); i++) {
            MultipartFile file = validFiles.get(i);
            String uuidName = Paths.get(savedPaths.get(i)).getFileName().toString();

            fileUploadRepository.save(FileUpload.builder()
                    .domainType("QNA")
                    .domainId(inquiryId)
                    .originalName(file.getOriginalFilename())
                    .uuidName(uuidName)
                    .fileSize(file.getSize())
                    .fileExt(getExt(file.getOriginalFilename()))
                    .filePath("notice/qna/" + uuidName)
                    .fileRole("qna")
                    .createdBy(String.valueOf(memberId))
                    .build());
        }
    }

    // 자동 마감
    private void closeIfExpired(Inquiry inquiry) {
        // 문의 자체가 없으면 종료
        if(inquiry == null) return;
        // 이미 closed된 문의면
        if(inquiry.getInquiryStatusEnum() == InquiryStatusEnum.CLOSED) return;
        // 답변이 없으면
        if(inquiry.getFirstAnswerAt() == null) return;

        LocalDateTime autoCloseAt = inquiry.getFirstAnswerAt().plusDays(AUTO_CLOSE);

        // 마감시간이 지났으면 autoCloseAt <= now
        if(!autoCloseAt.isAfter(LocalDateTime.now())){
            inquiry.setInquiryStatusEnum(InquiryStatusEnum.CLOSED);

            // 마감일 == null 이면 기록
            if(inquiry.getClosedAt() == null){
                inquiry.setClosedAt(LocalDateTime.now());
            }
        }
    }

    // inquiry Entity -> 화면용 DTO 변환
    private InquiryDto toDto(Inquiry inquiry) {
        // 자동 마감 시간
        LocalDateTime autoCloseAt = inquiry.getFirstAnswerAt() != null ? inquiry.getFirstAnswerAt().plusDays(AUTO_CLOSE) : null;

        // 대기중 상태면 수정가능
        boolean canEdit = inquiry.getInquiryStatusEnum() ==  InquiryStatusEnum.PENDING;
        // 마감이 아니면 댓글작성 가능
        boolean canComment = inquiry.getInquiryStatusEnum() != InquiryStatusEnum.CLOSED;
        // 답변 완료 상태면 솔루션 버튼 생성
        boolean showResolutionPrompt = inquiry.getInquiryStatusEnum() == InquiryStatusEnum.COMPLETED;



        return InquiryDto.builder()
                .inquiryId(inquiry.getInquiryId())
                .productId(inquiry.getProductId())
                .memberId(inquiry.getMemberId())
                .writerName(resolveMemberName(inquiry.getMemberId()))
                .type(inquiry.getType().name())
                .typeLabel(inquiry.getType().getLabel())
                .title(inquiry.getTitle())
                .content(inquiry.getContent())
                .emailNotify(inquiry.getEmailNotify())
                .email(inquiry.getEmail())
                .inquiryStatus(inquiry.getInquiryStatusEnum().name())
                .inquiryStatusLabel(inquiry.getInquiryStatusEnum().getLabel())
                .createdAt(inquiry.getCreatedAt())
                .firstAnswerAt(inquiry.getFirstAnswerAt())
                .closedAt(inquiry.getClosedAt())
                .autoCloseAt(autoCloseAt)
                .canEdit(canEdit)
                .canComment(canComment)
                .showResolutionPrompt(showResolutionPrompt)
                .build();
    }

    // inquiry_answer Entity -> 화면용 DTO 변환
    private InquiryAnswerDto toAnswerDto(InquiryAnswer answer) {
        return InquiryAnswerDto.builder()
                .commentId(answer.getCommentId())
                .inquiryId(answer.getInquiryId())
                .memberId(answer.getMemberId())
                .writerName(resolveMemberName(answer.getMemberId()))
                .content(answer.getContent())
                .createdAt(answer.getCreatedAt())
                .updatedAt(answer.getUpdatedAt())
                .isDeleted(answer.getIsDeleted())
                .build();
    }

    // 댓글 작성자/문의 작성자 이름 조회
    private String resolveMemberName(Long memberId) {
        return memberRepository.findById(memberId)
                .map(Member::getName)
                .orElse("알 수 없음");
    }

    // 이메일 미입력 시 로그인 계정 이메일 사용
    private String resolveEmail(String requestEmail, String defaultEmail) {
        if (requestEmail != null && !requestEmail.isBlank()) {
            return requestEmail;
        }
        return defaultEmail;
    }

    // 확장자 추출
    private String getExt(String originalName) {
        if (originalName == null || !originalName.contains(".")) {
            return "";
        }
        return originalName.substring(originalName.lastIndexOf('.') + 1).toLowerCase();
    }

    // 문의 마감
    @Transactional
    public void closeInquiryByuser(Long inquiryId, Long memberId) {
        Inquiry inquiry = inquiryRepository.findById(inquiryId)
                .filter(saved -> saved.getMemberId().equals(memberId))
                .orElseThrow(() -> new RuntimeException("문의가 없습니다."));

        if(inquiry.getInquiryStatusEnum() != InquiryStatusEnum.COMPLETED){
            throw new IllegalArgumentException("답변 완료 상태에서만 마감이 가능합니다.");
        }

        // 문의 마감하면 문의글을 closed로 바꾸고 시간 기록
        inquiry.setInquiryStatusEnum(InquiryStatusEnum.CLOSED);
        inquiry.setClosedAt(LocalDateTime.now());

    }

    @Transactional
    public void closeInquiryByAdmin(Long inquiryId) {
        Inquiry inquiry = inquiryRepository.findById(inquiryId)
                .orElseThrow(() -> new RuntimeException("문의가 없습니다."));

        if (inquiry.getInquiryStatusEnum() == InquiryStatusEnum.CLOSED) {
            throw new IllegalStateException("이미 마감된 문의입니다.");
        }

        inquiry.setInquiryStatusEnum(InquiryStatusEnum.CLOSED);
        inquiry.setClosedAt(LocalDateTime.now());
    }


    // 재질문 알림 요청
    @Transactional
    public void markAsRequestion(Long inquiryId, Long memberId) {
        Inquiry inquiry = inquiryRepository.findById(inquiryId)
                .filter(saved -> saved.getMemberId().equals(memberId))
                .orElseThrow(() -> new RuntimeException("문의가 없습니다."));

        if(inquiry.getInquiryStatusEnum() != InquiryStatusEnum.COMPLETED){
            throw new IllegalArgumentException("답변 완료 상태에서만 재질문이 가능합니다.");
        }

        inquiry.setInquiryStatusEnum(InquiryStatusEnum.REQUESTION);

        // 사용자가 답변 미해결을 선택했으므로 관리자에게 재질문 알림 전송
        memberRepository.findAllAdmins().forEach(admin -> {
            notificationService.notifyUser(
                    NotificationResponseDto.builder()
                            .targetEmail(admin.getEmail())
                            .type("QNA")
                            .title("1:1 문의 재질문 알림")
                            .content("사용자가 답변 미해결을 선택했습니다. 추가 답변이 필요합니다.")
                            .linkUrl("/cs/admin/qna/detail/" + inquiry.getInquiryId())
                            .scope("PRIVATE")
                            .important(true)
                            .build()
            );
        });
    }

    private void notifyInquiryAnswered(Inquiry inquiry) {
        String targetEmail = memberRepository.findById(inquiry.getMemberId())
                .map(Member::getEmail)
                .orElse(inquiry.getEmail());

        if (targetEmail == null || targetEmail.isBlank()) {
            return;
        }

        notificationService.notifyUser(
                NotificationResponseDto.builder()
                        .targetEmail(targetEmail)
                        .type("QNA")
                        .title("1:1 문의 답변 완료")
                        .content("문의하신 1:1 문의에 답변이 등록되었습니다.")
                        .linkUrl("/cs/qna/detail/" + inquiry.getInquiryId())
                        .scope("PRIVATE")
                        .important(false)
                        .build()
        );
    }

//  답변안된 1대1문의 관리자에게 알림
    @Transactional
    public void notifyUnansweredInquiry() {
        List<Inquiry> targets = inquiryRepository.findByInquiryStatusEnumIn(
                List.of(InquiryStatusEnum.PENDING, InquiryStatusEnum.REQUESTION)
        );

        if (targets == null || targets.isEmpty()) {
            return;
        }

        memberRepository.findAllAdmins().forEach(admin -> {
            notificationService.notifyUser(
                    NotificationResponseDto.builder()
                            .targetEmail(admin.getEmail())
                            .type("QNA")
                            .title("답변 대기 중인 1:1 문의가 있습니다.")
                            .content("답변이 필요한 1:1 문의가 " + targets.size() + "건 있습니다.")
                            .linkUrl("/cs/admin/qna")
                            .scope("PRIVATE")
                            .important(true)
                            .build()
            );
        });
    }



}
