package com.goodee.b2b.member;

import com.goodee.b2b.file.FileResponseDto;
import com.goodee.b2b.file.FileService;
import com.goodee.b2b.utils.ApiResponseDto;
import com.goodee.b2b.utils.exception.exs.AccessDeniedException;
import com.goodee.b2b.utils.notification.NotificationResponseDto;
import com.goodee.b2b.utils.notification.NotificationService;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.FileSystemException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class SellerApplicationService {

    private final DecideSellerAuthRepository sellerAuthR;
    private final MemberRepository memberR;
    private final AuthorityRepository authR;
    private final MemberAuthorityRepository memberAuthR;
    private final SellerGradeRepository sellerGradeR;
    private final MemberHistoryService historyS;
    private final FileService fileS;
    private final NotificationService notificationService;

    // 판매자 권한 신청
    @Transactional
    public ResponseEntity<ApiResponseDto> applySellerAuth(Long memberId, MemberSellerApplyRequestDto requestDto, List<MultipartFile> files){
        // catch에서 삭제하기 위해 생성
        List<String> savedPaths = new ArrayList<>();
        try{
            // 가입 이메일 중복 확인
            Member member = memberR.findById(memberId).orElseThrow(() -> new EntityNotFoundException("존재하지 않는 계정의 요청입니다."));
            if(member.getParentsEmail() != null) throw new AccessDeniedException("요청 권한이 없습니다.");

            // 권한 조회하기
            List<MemberAuthority> memberAuth = memberAuthR.findByMember(member);
            if(memberAuth == null || memberAuth.size() < 1) throw new EntityNotFoundException("권한이 없는 계정의 요청입니다.");
            MemberAuthority auth = memberAuth.getFirst();
            Authority authority = auth.getAuthority();
            if("ADMIN".equals(authority.getAuthorityName())) throw new AccessDeniedException("관리자는 사용할 수 없는 기능입니다.");
            if("SELLER".equals(authority.getAuthorityName()) || "FULL_RIGHT".equals(authority.getAuthorityName())) throw new AccessDeniedException("이미 획득 한 권한입니다.");
            // 상태 조회하기
            if(MemberStatus.PENDING_EMAIL.equals(member.getStatus())) throw new AccessDeniedException("이메일 인증이 완료되지 않은 계정입니다.");
            if(MemberStatus.PENDING_APPROVAL.equals(member.getStatus())) throw new AccessDeniedException("관리자가 승인하지 않은 회원 계정입니다.");
            if(!MemberStatus.ACTIVE.equals(member.getStatus())) throw new AccessDeniedException("허용되지 않은 권한을 가진 계정의 요청입니다.");

            if(files == null ||files.size() < 1) throw new FileSystemException("파일을 1개 이상 업로드 해야합니다.");

            // 파일 저장하기(PC)
            savedPaths = fileS.saveFiles(files, "SELLER", null);
            if(savedPaths == null || files.size() > savedPaths.size()) throw new FileSystemException("파일 저장에 실패했습니다. 다시 시도해주십시오.");

            // 판매자 신청 관련 테이블 저장? -> DB 생성
            DecideSellerAuth decideSellerAuth = DecideSellerAuth.builder()
                    .applier(member)
                    .saleCategory(requestDto.getCategoryName())
                    .decided(false)
                    .build();
            sellerAuthR.save(decideSellerAuth);

            // 파일 저장하기(DB)
            fileS.saveFilesToDb(files, savedPaths, "SELLER", decideSellerAuth.getId(), null);

            String beforeS = authority.getAuthorityName().equals("BUYER") ? "구매자 권한 보유" : "활동 권한 없음";

            // 활동 내역 저장
            MemberHistoryRequestDto historyRequestDto = MemberHistoryRequestDto.builder()
                    .targetColumn("authority")
                    .beforeValue(beforeS)
                    .afterValue("판매자 권한 신청")
                    .propose(MemberStatus.APPLIED)
                    .description("판매자 권한 신청")
                    .build();

            historyS.createHistory(member, historyRequestDto);

            notifyAllAdmins(
                    member.getEmail(),
                    "SELLER_APPLY", "판매자 권한 신청 접수",
                    member.getName() + " 회원이 판매자 권한을 신청했습니다. (분야: " + requestDto.getCategoryName() + ")",
                    "/admin/member/seller-approval"
            );

            return ResponseEntity.ok(ApiResponseDto.builder().success(true).message("성공적으로 판매자 권한 신청이 완료되었습니다.").build());

        }
        catch (Exception e){
            log.error(e.getMessage());
            if(savedPaths.size() > 0) fileS.deleteFiles(savedPaths);

            ApiResponseDto dto = ApiResponseDto.builder().success(false).message(e.getMessage()).build();
            return ResponseEntity.badRequest().body(dto);
        }
    }

    // 신청 상태 조회
    public DeciedSellerResponseDto getMyApply(Long memberId){
        Optional<DecideSellerAuth> apply = sellerAuthR.findFirstByApplierIdOrderByCreatedAtDesc(memberId);

        if(apply.isEmpty()) return null;
        DecideSellerAuth decideSellerAuth = apply.get();

        String result;
        if (!decideSellerAuth.isDecided()) {
            result = "PENDING";
        } else if (decideSellerAuth.isApproved()) {
            result = "APPROVED";
        } else {
            result = "REJECTED";
        }

        DeciedSellerResponseDto dto = DeciedSellerResponseDto.builder()
                .applied(true)
                .result(result)
                .reason(decideSellerAuth.getReason())
                .build();

        return dto;
    }

    // 현재 신청 상태 조회 (확장 정보 포함)
    public DeciedSellerResponseDto getMyCurrentApply(Long memberId){
        Optional<DecideSellerAuth> apply = sellerAuthR.findByApplierId(memberId);
        if(apply.isEmpty()) return DeciedSellerResponseDto.builder().applied(false).build();

        DecideSellerAuth auth = apply.get();
        List<FileResponseDto> attachments = fileS.getFiles("SELLER", auth.getId(), null);

        return DeciedSellerResponseDto.builder()
                .applied(true)
                .result(auth.isDecided() ? (auth.isApproved() ? "APPROVED" : "REJECTED") : "PENDING")
                .reason(auth.getReason())
                .applicationId(auth.getId())
                .saleCategory(auth.getSaleCategory())
                .appliedAt(auth.getCreatedAt())
                .attachments(attachments)
                .processedAt(auth.getUpdatedAt())
                .deciderName(auth.getDecider() != null ? auth.getDecider().getName() : null)
                .build();
    }

    // 신청 이력 조회
    public List<DeciedSellerResponseDto> getMyApplyHistory(Long memberId){
        List<DecideSellerAuth> allApps = sellerAuthR.findAllByApplierIdOrderByCreatedAtDesc(memberId);

        return allApps.stream().map(auth -> {
            // ▼ 첨부파일 정보 추가
            List<FileResponseDto> attachments = fileS.getFiles("SELLER", auth.getId(), null);

            return DeciedSellerResponseDto.builder()
                    .applied(true)
                    .result(auth.isDecided() ? (auth.isApproved() ? "APPROVED" : "REJECTED") : "PENDING")
                    .reason(auth.getReason())
                    .applicationId(auth.getId())
                    .saleCategory(auth.getSaleCategory())
                    .appliedAt(auth.getCreatedAt())
                    .attachments(attachments)
                    .processedAt(auth.getUpdatedAt())
                    .deciderName(auth.getDecider() != null ? auth.getDecider().getName() : null)
                    .build();
        }).collect(Collectors.toList());
    }

    // 관리자용 신청 목록 조회
    public Page<SellerApplicationListDto> getApplications(
            Pageable pageable, String status, String searchKeyword, String category) {
        return sellerAuthR.findApplicationsWithFilters(pageable, status, searchKeyword, category);
    }

    // 상세 조회
    public SellerApplicationDetailDto getApplicationDetail(Long applicationId) {
        DecideSellerAuth application = sellerAuthR.findByIdWithDetails(applicationId)
                .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 신청입니다."));

        // 첨부파일 조회
        List<FileResponseDto> attachments = fileS.getFiles("SELLER", applicationId, null);

        return convertToDetailDto(application, attachments);
    }

    // 특정 사용자의 전체 신청 이력 조회 (관리자용)
    public List<DeciedSellerResponseDto> getUserApplicationHistory(Long userId) {
        List<DecideSellerAuth> allApps = sellerAuthR.findAllByApplierIdOrderByCreatedAtDesc(userId);

        return allApps.stream().map(auth -> {
            List<FileResponseDto> attachments = fileS.getFiles("SELLER", auth.getId(), null);

            return DeciedSellerResponseDto.builder()
                    .applied(true)
                    .result(auth.isDecided() ? (auth.isApproved() ? "APPROVED" : "REJECTED") : "PENDING")
                    .reason(auth.getReason())
                    .applicationId(auth.getId())
                    .saleCategory(auth.getSaleCategory())
                    .appliedAt(auth.getCreatedAt())
                    .attachments(attachments)
                    .processedAt(auth.getUpdatedAt())
                    .deciderName(auth.getDecider() != null ? auth.getDecider().getName() : null)
                    .build();
        }).collect(Collectors.toList());
    }

    // 사용자 정보를 포함한 신청 이력 조회 (관리자 페이지용)
    public ResponseEntity<ApiResponseDto> getUserApplicationHistoryWithUserInfo(Long userId) {
        try {
            Member user = memberR.findById(userId)
                    .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 사용자입니다."));

            List<DeciedSellerResponseDto> history = getUserApplicationHistory(userId);

            // 사용자 정보 포함한 응답 객체
            Map<String, Object> response = Map.of(
                    "userInfo", Map.of(
                            "id", user.getId(),
                            "name", user.getName(),
                            "bizName", user.getBizName(),
                            "email", user.getEmail()
                    ),
                    "applications", history
            );

            return ResponseEntity.ok(ApiResponseDto.builder()
                    .success(true)
                    .message("신청 이력 조회 성공")
                    .data(response)
                    .build());

        } catch (Exception e) {
            log.error("사용자 신청 이력 조회 중 오류: {}", e.getMessage());
            return ResponseEntity.badRequest().body(ApiResponseDto.builder()
                    .success(false)
                    .message(e.getMessage())
                    .build());
        }
    }

    // 승인
    @Transactional
    public ResponseEntity<ApiResponseDto> approveApplication(Long applicationId, Long adminId) {
        try {
            DecideSellerAuth application = sellerAuthR.findById(applicationId)
                    .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 신청입니다."));

            if (application.isDecided()) {
                throw new IllegalStateException("이미 처리된 신청입니다.");
            }

            Member admin = memberR.findById(adminId)
                    .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 관리자입니다."));

            // 신청자 권한을 BUYER → FULL_RIGHT로 변경
            updateMemberAuthority(application.getApplier(), "FULL_RIGHT");

            // 신청 승인 처리
            application.setDecided(true);
            application.setApproved(true);
            application.setDecider(admin);
            sellerAuthR.save(application);

            // 멤버 SellerGrade 업데이트
            Member applier = application.getApplier();
            SellerGrade sellerGrade = sellerGradeR.getReferenceById(2L);
            applier.setSellerGrade(sellerGrade);

            // 히스토리 기록
            MemberHistoryRequestDto approveHistoryDto = MemberHistoryRequestDto.builder()
                    .targetColumn("authority")
                    .beforeValue("구매자")
                    .afterValue("판매자 + 구매자")
                    .propose(MemberStatus.GRANTED)  // ← 승인 상태로 변경
                    .description("관리자 승인")
                    .build();

            historyS.createHistory(application.getApplier(), approveHistoryDto);

            notificationService.notifyUser(
                    buildNotice("ADMIN", application.getApplier().getEmail(),
                            "SELLER_APPLY", "판매자 권한 승인",
                            "판매자 권한 신청이 승인되었습니다. 이제 상품을 등록하실 수 있습니다.",
                            "/mypage")
            );

            return ResponseEntity.ok(ApiResponseDto.builder()
                    .success(true)
                    .message("판매자 신청을 승인했습니다.")
                    .build());

        } catch (Exception e) {
            log.error("판매자 신청 승인 중 오류: {}", e.getMessage());
            return ResponseEntity.badRequest().body(ApiResponseDto.builder()
                    .success(false)
                    .message(e.getMessage())
                    .build());
        }
    }

    // 반려
    @Transactional
    public ResponseEntity<ApiResponseDto> rejectApplication(Long applicationId, Long adminId, String reason) {
        try {
            DecideSellerAuth application = sellerAuthR.findById(applicationId)
                    .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 신청입니다."));

            if (application.isDecided()) {
                throw new IllegalStateException("이미 처리된 신청입니다.");
            }

            Member admin = memberR.findById(adminId)
                    .orElseThrow(() -> new EntityNotFoundException("존재하지 않는 관리자입니다."));

            // 신청 반려 처리
            application.setDecided(true);
            application.setApproved(false);
            application.setReason(reason);
            application.setDecider(admin);
            sellerAuthR.save(application);

            // 히스토리 기록
            MemberHistoryRequestDto rejectHistoryDto = MemberHistoryRequestDto.builder()
                    .targetColumn("authority")
                    .beforeValue("구매자")
                    .afterValue("구매자")  // 권한 상태 유지
                    .propose(MemberStatus.REJECTED_APPLIED)  // ← 반려 상태로 변경
                    .description("판매자 권한 반려: " + reason)
                    .build();

            historyS.createHistory(application.getApplier(), rejectHistoryDto);

            notificationService.notifyUser(
                    buildNotice("ADMIN", application.getApplier().getEmail(),
                            "SELLER_APPLY", "판매자 권한 반려",
                            "판매자 권한 신청이 반려되었습니다. 사유: " + reason,
                            "/mypage")
            );

            return ResponseEntity.ok(ApiResponseDto.builder()
                    .success(true)
                    .message("판매자 신청을 반려했습니다.")
                    .build());

        } catch (Exception e) {
            log.error("판매자 신청 반려 중 오류: {}", e.getMessage());
            return ResponseEntity.badRequest().body(ApiResponseDto.builder()
                    .success(false)
                    .message(e.getMessage())
                    .build());
        }
    }

    // Private helper methods

    private void validateMemberAuthority(Member member) {
        List<MemberAuthority> memberAuths = memberAuthR.findByMember(member);
        if (memberAuths.isEmpty()) {
            throw new IllegalStateException("권한이 없는 계정입니다.");
        }

        String authorityName = memberAuths.get(0).getAuthority().getAuthorityName();
        if (!"BUYER".equals(authorityName)) {
            throw new IllegalStateException("구매자 권한이 있는 계정만 판매자 신청이 가능합니다.");
        }
    }

    private void updateMemberAuthority(Member member, String newAuthorityName) {
        List<MemberAuthority> memberAuths = memberAuthR.findByMember(member);
        MemberAuthority currentAuth = memberAuths.get(0);

        Authority newAuthority = authR.findByauthorityName(newAuthorityName)
                .orElseThrow(() -> new EntityNotFoundException("권한을 찾을 수 없습니다."));

        currentAuth.setAuthority(newAuthority);
        memberAuthR.save(currentAuth);
    }

    private NotificationResponseDto buildNotice(String writerEmail,
                                                String targetEmail,
                                                String type,
                                                String title,
                                                String content,
                                                String linkUrl) {
        return NotificationResponseDto.builder()
                .targetEmail(targetEmail)
                .type(type)
                .title(title)
                .content(content)
                .linkUrl(linkUrl)
                .scope("PRIVATE")
                .important(false)
                .build();
    }

    private void notifyAllAdmins(String writerEmail,
                                 String type,
                                 String title,
                                 String content,
                                 String linkUrl) {
        memberR.findAllAdmins()
                .forEach(admin -> notificationService.notifyUser(
                        buildNotice(writerEmail, admin.getEmail(), type, title, content, linkUrl)
                ));
    }

    private SellerApplicationDetailDto convertToDetailDto(DecideSellerAuth application, List<FileResponseDto> attachments) {
        Member applier = application.getApplier();
        Member decider = application.getDecider();

        return SellerApplicationDetailDto.builder()
                .id(application.getId())
                // 신청자 정보
                .applierId(applier.getId())
                .applierEmail(applier.getEmail())
                .applierName(applier.getName())
                .applierBizNo(applier.getBizNo())
                .applierBizName(applier.getBizName())
                .applierBizCeo(applier.getBizCeo())
                .applierBizSector(applier.getBizSector())
                .applierBizAddress(applier.getBizAddress())
                .applierBizTel(applier.getBizTel())
                .applierManagerName(applier.getManagerName())
                .applierManagerPhone(applier.getManagerPhone())
                // 신청 정보
                .saleCategory(application.getSaleCategory())
                .appliedAt(application.getCreatedAt())
                .attachments(attachments)
                // 처리 정보
                .decided(application.isDecided())
                .approved(application.isApproved())
                .reason(application.getReason())
                .processedAt(application.getUpdatedAt())
                // 처리자 정보
                .deciderId(decider != null ? decider.getId() : null)
                .deciderName(decider != null ? decider.getName() : null)
                .build();
    }
}