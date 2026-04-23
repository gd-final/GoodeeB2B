package com.goodee.b2b.cs;

import com.goodee.b2b.file.FilePathProperties;
import com.goodee.b2b.file.FileUpload;
import com.goodee.b2b.file.FileUploadRepository;
import com.goodee.b2b.security.CustomUserDetails;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.net.MalformedURLException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

@Controller
public class CsController {
    private final NoticeService noticeService;
    private final FaqService faqService;
    private final InquiryService inquiryService;
    private final FilePathProperties filePathProperties;
    private final FileUploadRepository fileUploadRepository;

    public CsController(NoticeService noticeService,
                        FaqService faqService,
                        InquiryService inquiryService,
                        FilePathProperties filePathProperties, FileUploadRepository fileUploadRepository) {
        this.noticeService = noticeService;
        this.faqService = faqService;
        this.inquiryService = inquiryService;
        this.filePathProperties = filePathProperties;
        this.fileUploadRepository = fileUploadRepository;
    }

    // 고객센터 메인
    @GetMapping("/cs")
    public String guidePage(Model model) {
        Pageable pageable = PageRequest.of(0, 5);
        model.addAttribute("noticeList", noticeService.findNotice(null, "all", null, pageable).getContent());
        return "cs/guide";
    }

    // ---------------------------------------------- 공지 --------------------------------------------------------------

    // 공지사항 목록 페이지
    @GetMapping("/cs/notice")
    public String noticePage(@RequestParam(defaultValue = "0") int page,
                             @RequestParam(required = false) String tag,
                             @RequestParam(defaultValue = "all") String searchType,
                             @RequestParam(required = false) String keyword,
                             Model model) {
        if (page < 0) page = 0;

        Pageable pageable = PageRequest.of(page, 10);
        Page<NoticeListDto> noticePage = noticeService.findNotice(tag, searchType, keyword, pageable);

        if (page >= noticePage.getTotalPages() && noticePage.getTotalPages() > 0) {
            return "redirect:/cs/notice?page=0" + (tag != null ? "&tag=" + tag : "");
        }

        model.addAttribute("tag", tag);
        model.addAttribute("searchType", searchType);
        model.addAttribute("keyword", keyword);
        model.addAttribute("totalCount", noticePage.getTotalElements());
        model.addAttribute("noticeList", noticePage.getContent());
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", noticePage.getTotalPages());
        model.addAttribute("selectedTag", tag == null ? "all" : tag);
        model.addAttribute("pageNumbers", IntStream.rangeClosed(1, noticePage.getTotalPages()).boxed().toList());
        return "cs/notice/notice";
    }

    // 공지 작성 페이지(어드민)
    @GetMapping("/cs/admin/notice/write")
    public String noticeWritePage() {
        return "cs/notice/notice_write";
    }

    // 공지 작성(어드민)
    @PostMapping("/cs/admin/notice/write")
    public String noticeWrite(@ModelAttribute NoticeDto dto,
                              @RequestParam(value = "attachments", required = false) List<MultipartFile> attachments,
                              @AuthenticationPrincipal CustomUserDetails user) {
        noticeService.writeNotice(dto, user.getMemberId(), attachments);
        return "redirect:/cs/notice";
    }

    // 공지 수정 페이지(어드민)
    @GetMapping("/cs/admin/notice/update/{id}")
    public String noticeUpdatePage(@PathVariable("id") Long id, Model model) {
        NoticeDto dto = noticeService.findById(id);

        if (dto == null) {
            return "redirect:/cs/notice";
        }

        model.addAttribute("notice", dto);
        model.addAttribute("attachmentList", noticeService.getAttachmentDtos(id));
        return "cs/notice/notice_update";
    }

    // 공지 수정(어드민)
    @PostMapping("/cs/admin/notice/update")
    public String update(@ModelAttribute NoticeDto dto,
                         @RequestParam(value = "attachments", required = false) List<MultipartFile> attachments) {
        noticeService.update(dto, attachments);
        return "redirect:/cs/notice/detail/" + dto.getNoticeId();
    }

    @PostMapping("/cs/admin/notice/{noticeId}/file/{fileId}/delete")
    public String deleteNoticeAttachment(@PathVariable("noticeId") Long noticeId,
                                         @PathVariable("fileId") Long fileId) {
        noticeService.deleteAttachment(noticeId, fileId);
        return "redirect:/cs/admin/notice/update/" + noticeId;
    }

    // 공지 삭제(어드민)
    @PostMapping("/cs/admin/notice/delete/{id}")
    public String delete(@PathVariable Long id) {
        noticeService.delete(id);
        return "redirect:/cs/notice";
    }

    // 공지 상세
    @GetMapping("/cs/notice/detail/{id}")
    public String noticeDetailPage(@PathVariable("id") Long id, Model model) {
        NoticeDto dto = noticeService.findById(id);
        NoticeDto prev = noticeService.findPrev(id);
        NoticeDto next = noticeService.findNext(id);

        if (dto == null) {
            return "redirect:/cs/notice";
        }

        model.addAttribute("notice", dto);
        model.addAttribute("prevNotice", prev);
        model.addAttribute("nextNotice", next);
        // 첨부파일 목록 추가
        model.addAttribute("attachmentList", noticeService.getAttachmentDtos(id));
        return "cs/notice/notice_detail";
    }

    // 첨부파일 다운로드 엔드포인트
    @GetMapping("/cs/notice/file/{fileId}")
    public ResponseEntity<Resource> downloadNoticeFile(@PathVariable("fileId") Long fileId) throws MalformedURLException {
        FileUpload file = fileUploadRepository.findById(fileId)
                .orElseThrow(() -> new IllegalArgumentException("첨부파일이 없습니다."));

        Path path = Paths.get(filePathProperties.getDomainPath("notice"), file.getUuidName());
        Resource resource = new UrlResource(path.toUri());

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment()
                                .filename(file.getOriginalName(), StandardCharsets.UTF_8)
                                .build()
                                .toString())
                .body(resource);
    }


    // ---------------------------------------------- FAQ --------------------------------------------------------------

    // faq 목록 페이지
    @GetMapping("/cs/faq")
    public String faqPage(@RequestParam(defaultValue = "0") int page,
                          @RequestParam(required = false) String tag,
                          @RequestParam(defaultValue = "all") String searchType,
                          @RequestParam(required = false) String keyword,
                          Model model) {
        if (page < 0) page = 0;

        Pageable pageable = PageRequest.of(page, 20);
        Page<FaqListDto> faqPage = faqService.findFaqList(tag, searchType, keyword, pageable);

        if (page >= faqPage.getTotalPages() && faqPage.getTotalPages() > 0) {
            return "redirect:/cs/faq?page=0" + (tag != null ? "&tag=" + tag : "");
        }

        model.addAttribute("tag", tag);
        model.addAttribute("searchType", searchType);
        model.addAttribute("keyword", keyword);
        model.addAttribute("faqList", faqPage.getContent());
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", faqPage.getTotalPages());
        model.addAttribute("selectedTag", tag == null ? "all" : tag);
        model.addAttribute("pageNumbers", IntStream.rangeClosed(1, faqPage.getTotalPages()).boxed().toList());
        return "cs/faq/faq";
    }

    // faq 수정 페이지(어드민)
    @GetMapping("/cs/admin/faq/update/{id}")
    public String faqUpdatePage(@PathVariable("id") Long id, Model model) {
        FaqListDto dto = faqService.findById(id);

        if (dto == null) {
            return "redirect:/cs/faq";
        }

        model.addAttribute("faq", dto);
        return "cs/faq/faq_update";
    }

    // faq 작성 페이지(어드민)
    @GetMapping("/cs/admin/faq/write")
    public String faqWritePage() {
        return "cs/faq/faq_write";
    }

    // faq 작성(어드민)
    @PostMapping("/cs/admin/faq/write")
    public String faqWrite(@ModelAttribute FaqDto dto, @AuthenticationPrincipal CustomUserDetails user) {
        faqService.writeFaq(dto, user.getMemberId());
        return "redirect:/cs/faq";
    }

    // faq 수정(어드민)
    @PostMapping("/cs/admin/faq/update")
    public String update(@ModelAttribute FaqListDto dto) {
        faqService.update(dto);
        return "redirect:/cs/faq";
    }

    // faq 삭제(어드민)
    @PostMapping("/cs/admin/faq/delete/{id}")
    public String faqdelete(@PathVariable Long id) {
        faqService.delete(id);
        return "redirect:/cs/faq";
    }

    // ---------------------------------------------- 1:1 --------------------------------------------------------------

    // 유저 qna 목록
    @GetMapping({"/cs/qna", "/cs/qna/list"})
    public String list(@AuthenticationPrincipal CustomUserDetails user,
                       @RequestParam(defaultValue = "all") String type,
                       @RequestParam(defaultValue = "all") String status,
                       @RequestParam(defaultValue = "all") String searchType,
                       @RequestParam(defaultValue = "") String keyword,
                       @RequestParam(defaultValue = "0") int page,
                       Model model) {
        if (page < 0) page = 0;

        Page<InquiryDto> result = inquiryService.getUserList(user.getMemberId(), type, status, searchType, keyword, page);

        if (page >= result.getTotalPages() && result.getTotalPages() > 0) {
            return "redirect:/cs/qna?page=0";
        }

        model.addAttribute("list", result.getContent());
        model.addAttribute("totalPages", result.getTotalPages());
        model.addAttribute("currentPage", page);
        model.addAttribute("pageNumbers", IntStream.rangeClosed(1, result.getTotalPages()).boxed().toList());
        model.addAttribute("type", type);
        model.addAttribute("status", status);
        model.addAttribute("searchType", searchType);
        model.addAttribute("keyword", keyword);
        model.addAttribute("inquiryTypes", InquiryTypeEnum.values());
        model.addAttribute("listUrl", "/cs/qna");
        return "cs/qna/qna_answer_list_user";
    }

    // 기존 링크 호환용 작성 경로
    @GetMapping("/cs-inquiry")
    public String legacyInquiryWriteRedirect() {
        return "redirect:/cs/qna/write";
    }

    // 기존 링크 호환용 목록 경로
    @GetMapping("/cs-my-inquiry")
    public String legacyInquiryListRedirect() {
        return "redirect:/cs/qna";
    }

    // 유저 qna 작성 페이지
    @GetMapping("/cs/qna/write")
    public String inquiryWritePage(@AuthenticationPrincipal CustomUserDetails user, Model model) {
        model.addAttribute("inquiryTypes", InquiryTypeEnum.values());
        model.addAttribute("replyEmail", user.getUsername());
        return "cs/qna/qnawrite";
    }

    // 유저 qna 작성
    @PostMapping("/cs/qna/write")
    public String inquiryWrite(@ModelAttribute InquiryDto dto,
                               @RequestParam(value = "attachments", required = false) List<MultipartFile> attachments,
                               @AuthenticationPrincipal CustomUserDetails user) {
        inquiryService.writeInquiry(dto, user.getMemberId(), user.getUsername(), attachments);
        return "redirect:/cs/qna";
    }

    // 유저 qna 상세
    @GetMapping("/cs/qna/detail/{id}")
    public String inquiryDetailPage(@PathVariable("id") Long id,
                                    @RequestParam(value = "editCommentId", required = false) Long editCommentId,
                                    @AuthenticationPrincipal CustomUserDetails user,
                                    Model model) {
        InquiryDto inquiry = inquiryService.findUserInquiry(id, user.getMemberId());
        if (inquiry == null) {
            return "redirect:/cs/qna";
        }

        model.addAttribute("inquiry", inquiry);
        model.addAttribute("replyList", inquiryService.getAnswers(id));
        model.addAttribute("attachmentList", inquiryService.getAttachmentDtos(id));
        model.addAttribute("currentUserId", user.getMemberId());
        model.addAttribute("editCommentId", editCommentId);
        model.addAttribute("isAdmin", isAdmin(user));
        model.addAttribute("detailBasePath", "/cs/qna/detail/");
        model.addAttribute("answerActionPath", "/cs/qna/detail/" + id + "/comment");
        model.addAttribute("listUrl", "/cs/qna");
        return "cs/qna/qna_answer_detail";
    }

    // 유저 qna 수정 페이지
    @GetMapping("/cs/qna/edit/{id}")
    public String inquiryEditPage(@PathVariable("id") Long id,
                                  @AuthenticationPrincipal CustomUserDetails user,
                                  Model model) {
        InquiryDto inquiry = inquiryService.findUserInquiry(id, user.getMemberId());
        if (inquiry == null) {
            return "redirect:/cs/qna";
        }

        if ("COMPLETED".equals(inquiry.getInquiryStatus())) {
            return "redirect:/cs/qna/detail/" + id;
        }

        model.addAttribute("inquiry", inquiry);
        model.addAttribute("inquiryTypes", InquiryTypeEnum.values());
        model.addAttribute("attachmentList", inquiryService.getAttachmentDtos(id));
        return "cs/qna/qnaedit";
    }

    // 유저 qna 수정
    @PostMapping("/cs/qna/{id}/update")
    public String inquiryUpdate(@PathVariable("id") Long id,
                                @ModelAttribute InquiryDto dto,
                                @RequestParam(value = "attachments", required = false) List<MultipartFile> attachments,
                                @AuthenticationPrincipal CustomUserDetails user) {
        inquiryService.updateUserInquiry(id, dto, user.getMemberId(), user.getUsername(), attachments);
        return "redirect:/cs/qna/detail/" + id;
    }

    // 유저 qna 삭제
    @PostMapping("/cs/qna/delete/{id}")
    public String inquiryDelete(@PathVariable("id") Long id,
                                @AuthenticationPrincipal CustomUserDetails user) {
        inquiryService.deleteUserInquiry(id, user.getMemberId());
        return "redirect:/cs/qna";
    }

    // 유저 댓글 등록
    @PostMapping("/cs/qna/detail/{id}/comment")
    public String inquiryComment(@PathVariable("id") Long id,
                                 @RequestParam("content") String content,
                                 @AuthenticationPrincipal CustomUserDetails user) {
        inquiryService.addUserComment(id, content, user.getMemberId());
        return "redirect:/cs/qna/detail/" + id;
    }

    // 유저 댓글 수정
    @PostMapping("/cs/qna/detail/{id}/comment/{commentId}/update")
    public String inquiryCommentUpdate(@PathVariable("id") Long id,
                                       @PathVariable("commentId") Long commentId,
                                       @RequestParam("content") String content,
                                       @AuthenticationPrincipal CustomUserDetails user) {
        inquiryService.updateUserComment(id, commentId, content, user.getMemberId());
        return "redirect:/cs/qna/detail/" + id;
    }

    // 유저 댓글 수정 비동기
    @PostMapping("/cs/qna/detail/{id}/comment/{commentId}/update-async")
    @ResponseBody
    public Map<String, Object> inquiryCommentUpdateAsync(@PathVariable("id") Long id,
                                                         @PathVariable("commentId") Long commentId,
                                                         @RequestParam("content") String content,
                                                         @AuthenticationPrincipal CustomUserDetails user) {
        inquiryService.updateUserComment(id, commentId, content, user.getMemberId());
        return commentUpdateResponse(content);
    }

    // 유저 댓글 삭제
    @PostMapping("/cs/qna/detail/{id}/comment/{commentId}/delete")
    public String inquiryCommentDelete(@PathVariable("id") Long id,
                                       @PathVariable("commentId") Long commentId,
                                       @AuthenticationPrincipal CustomUserDetails user) {
        inquiryService.deleteUserComment(id, commentId, user.getMemberId());
        return "redirect:/cs/qna/detail/" + id;
    }

    // 관리자 qna 목록대
    @GetMapping({"/cs/admin/qna", "/cs/admin/qna/list"})
    public String adminInquiryList(@RequestParam(defaultValue = "all") String type,
                                   @RequestParam(defaultValue = "all") String status,
                                   @RequestParam(defaultValue = "all") String searchType,
                                   @RequestParam(defaultValue = "") String keyword,
                                   @RequestParam(defaultValue = "0") int page,
                                   Model model) {
        if (page < 0) page = 0;

        Page<InquiryDto> result = inquiryService.getAdminList(type, status, searchType, keyword, page);

        model.addAttribute("list", result.getContent());
        model.addAttribute("totalPages", result.getTotalPages());
        model.addAttribute("currentPage", page);
        model.addAttribute("pageNumbers", IntStream.rangeClosed(1, result.getTotalPages()).boxed().toList());
        model.addAttribute("type", type);
        model.addAttribute("status", status);
        model.addAttribute("searchType", searchType);
        model.addAttribute("keyword", keyword);
        model.addAttribute("inquiryTypes", InquiryTypeEnum.values());
        model.addAttribute("listUrl", "/cs/admin/qna");
        return "cs/qna/qna_answer_list_admin";
    }

    // 관리자 qna 상세
    @GetMapping("/cs/admin/qna/detail/{id}")
    public String adminInquiryDetail(@PathVariable("id") Long id,
                                     @AuthenticationPrincipal CustomUserDetails user,
                                     Model model) {
        InquiryDto inquiry = inquiryService.findAnyInquiry(id);
        if (inquiry == null) {
            return "redirect:/cs/admin/qna";
        }

        model.addAttribute("inquiry", inquiry);
        model.addAttribute("replyList", inquiryService.getAnswers(id));
        model.addAttribute("attachmentList", inquiryService.getAttachmentDtos(id));
        model.addAttribute("currentUserId", user.getMemberId());
        model.addAttribute("editCommentId", null);
        model.addAttribute("isAdmin", isAdmin(user));
        model.addAttribute("detailBasePath", "/cs/admin/qna/detail/");
        model.addAttribute("answerActionPath", "/cs/admin/qna/detail/" + id + "/answer");
        model.addAttribute("listUrl", "/cs/admin/qna");
        return "cs/qna/qna_answer_detail";
    }

    // 관리자 댓글 등록
    @PostMapping("/cs/admin/qna/detail/{id}/answer")
    public String adminInquiryAnswer(@PathVariable("id") Long id,
                                     @RequestParam("content") String content,
                                     @AuthenticationPrincipal CustomUserDetails user) {
        inquiryService.addAdminAnswer(id, content, user.getMemberId());
        return "redirect:/cs/admin/qna/detail/" + id;
    }

    // 관리자 댓글 수정 비동기
    // 본인 댓글만 수정 가능
    @PostMapping("/cs/admin/qna/detail/{id}/comment/{commentId}/update-async")
    @ResponseBody
    public Map<String, Object> adminInquiryCommentUpdateAsync(@PathVariable("id") Long id,
                                                              @PathVariable("commentId") Long commentId,
                                                              @RequestParam("content") String content,
                                                              @AuthenticationPrincipal CustomUserDetails user) {
        inquiryService.updateAdminComment(id, commentId, content, user.getMemberId());
        return commentUpdateResponse(content);
    }

    // 관리자 댓글 삭제
    @PostMapping("/cs/admin/qna/detail/{id}/comment/{commentId}/delete")
    public String adminInquiryCommentDelete(@PathVariable("id") Long id,
                                            @PathVariable("commentId") Long commentId) {
        inquiryService.deleteAdminComment(id, commentId);
        return "redirect:/cs/admin/qna/detail/" + id;
    }

    // qna 첨부파일 다운로드
    @GetMapping("/cs/qna/file/{fileId}")
    public ResponseEntity<Resource> downloadQnaFile(@PathVariable("fileId") Long fileId) throws MalformedURLException {
        FileUpload file = fileUploadRepository.findById(fileId)
                .orElseThrow(() -> new IllegalArgumentException("첨부파일이 없습니다."));

        if (!"QNA".equals(file.getDomainType()) || Boolean.TRUE.equals(file.getIsDeleted())) {
            throw new IllegalArgumentException("잘못된 첨부파일 요청");
        }

        Path path = Paths.get(filePathProperties.getDomainPath("notice"), "qna", file.getUuidName());
        Resource resource = new UrlResource(path.toUri());

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment()
                                .filename(file.getOriginalName(), StandardCharsets.UTF_8)
                                .build()
                                .toString())
                .body(resource);
    }

    // qna 관리자 권한 체크
    private boolean isAdmin(CustomUserDetails user) {
        return user.getAuthorities().stream()
                .anyMatch(authority -> List.of("ADMIN", "MEMBER_APPROVAL", "ORDER_MANAGER", "PRODUCT_MANAGER", "MASTER")
                        .contains(authority.getAuthority()));
    }

    // 댓글 수정 응답
    private Map<String, Object> commentUpdateResponse(String content) {
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("success", true);
        response.put("content", content.trim());
        response.put("editedLabel", "(수정됨)");
        return response;
    }

    // 질문 마감
    @PostMapping("/cs/qna/detail/{id}/close")
    public String closeInquiry(@PathVariable("id") Long id,
                               @AuthenticationPrincipal CustomUserDetails user) {
        inquiryService.closeInquiryByuser(id, user.getMemberId());
        return "redirect:/cs/qna/detail/" + id;
    }

    // 어드민 질문 마감
    @PostMapping("/cs/admin/qna/detail/{id}/close")
    public String AdmincloseInquiry(@PathVariable("id") Long id) {
        inquiryService.closeInquiryByAdmin(id);
        return "redirect:/cs/admin/qna/detail/" + id;
    }

    // 재질문 요청
    @PostMapping("/cs/qna/detail/{id}/requestion")
    public String requestion(@PathVariable("id") Long id,
                                    @AuthenticationPrincipal CustomUserDetails user) {
        inquiryService.markAsRequestion(id, user.getMemberId());
        return "redirect:/cs/qna/detail/" + id;
    }
}
