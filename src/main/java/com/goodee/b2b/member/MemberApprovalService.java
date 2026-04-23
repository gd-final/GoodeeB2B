package com.goodee.b2b.member;

import com.goodee.b2b.file.FileResponseDto;
import com.goodee.b2b.file.FileService;
import com.goodee.b2b.sms.JavaMailService;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MemberApprovalService {

    private final MemberRepository memberRepository;
    private final MemberHistoryRepository memberHistoryRepository;
    private final JavaMailService javaMailService;
    private final AuthorityRepository authorityRepository;
    private final MemberAuthorityRepository memberAuthorityRepository;
    private final BuyerGradeRepository buyerGradeRepository;

    @Autowired
    private FileService fileService;

    public Page<MemberApprovalListDto> getApprovalMembers(
            MemberApprovalSearchDto searchDto, Pageable pageable) {
        return memberRepository.searchApprovalMembers(searchDto, pageable);
    }

    public MemberApprovalDetailDto getApprovalDetail(Long memberId) {
        return memberRepository.findApprovalDetailById(memberId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "회원을 찾을 수 없습니다. id=" + memberId));
    }

    public List<FileResponseDto> getMemberSignupFiles(Long memberId) {
        try {
            return fileService.getFiles("SIGNUP", memberId, null);
        } catch (Exception e) {
            log.warn("회원 ID {}의 제출 파일 조회 실패: {}", memberId, e.getMessage());
            return Collections.emptyList();
        }
    }

    @Transactional
    public void approve(Long memberId) {
        Member member = findMemberOrThrow(memberId);
        validateApprovable(member);

        MemberStatus before = member.getStatus();
        member.setStatus(MemberStatus.ACTIVE);


        Authority buyerAuthority = authorityRepository.findByauthorityName("BUYER")
                .orElseThrow(() -> new RuntimeException("BUYER 권한을 찾을 수 없습니다."));

        MemberAuthority memberAuthority = MemberAuthority.builder()
                .member(member)
                .authority(buyerAuthority)
                .build();
        memberAuthorityRepository.save(memberAuthority);

        BuyerGrade silver = buyerGradeRepository.getReferenceById(2L);
        member.setBuyerGrade(silver);

        saveHistory(member, before, MemberStatus.ACTIVE,
                "승인 완료", MemberStatus.ACTIVE, "회원가입 승인");

        // 승인 메일 (비동기 — 실패해도 트랜잭션 영향 없음)
        javaMailService.sendApprovalMail(member.getEmail(), member.getName());
    }

    @Transactional
    public void reject(Long memberId, String reason) {
        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("반려 사유는 필수입니다.");
        }

        Member member = findMemberOrThrow(memberId);
        validateRejectable(member);

        MemberStatus before = member.getStatus();
        member.setStatus(MemberStatus.REJECTED);

        saveHistory(member, before, MemberStatus.REJECTED,
                "반려", MemberStatus.REJECTED, reason);

        // 반려 메일 (비동기)
        javaMailService.sendRejectMail(member.getEmail(), member.getName(), reason);
    }


    public String getRejectReason(Long memberId) {
        try {
            return memberHistoryRepository
                    .findTopByTargetIdAndTargetColumnAndProposeOrderByCreatedDesc(
                            memberId, "status", MemberStatus.REJECTED)
                    .map(MemberHistory::getDescription)
                    .orElse(null);
        } catch (Exception e) {
            log.warn("반려 사유 조회 실패. memberId={}", memberId, e);
            return null;
        }
    }

    // ===== private =====

    private Member findMemberOrThrow(Long memberId) {
        return memberRepository.findById(memberId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "회원을 찾을 수 없습니다. id=" + memberId));
    }

    private void validateApprovable(Member member) {
        MemberStatus status = member.getStatus();
        if (status != MemberStatus.PENDING_APPROVAL && status != MemberStatus.REJECTED) {
            throw new IllegalStateException(
                    "승인할 수 없는 상태입니다. 현재 상태: " + status);
        }
    }

    private void validateRejectable(Member member) {
        if (member.getStatus() != MemberStatus.PENDING_APPROVAL) {
            throw new IllegalStateException(
                    "반려할 수 없는 상태입니다. 현재 상태: " + member.getStatus());
        }
    }

    private void saveHistory(Member member, MemberStatus before, MemberStatus after,
                             String afterLabel, MemberStatus propose, String description) {
        MemberHistory history = MemberHistory.builder()
                .target(member)
                .targetColumn("status")
                .beforeValue(toLabel(before))
                .afterValue(afterLabel)
                .propose(propose)
                .description(description)
                .build();

        memberHistoryRepository.save(history);
    }

    private String toLabel(MemberStatus status) {
        return switch (status) {
            case ACTIVE -> "활성";
            case PENDING_EMAIL -> "이메일 인증 대기";
            case PENDING_APPROVAL -> "승인 대기";
            case REJECTED -> "반려";
            case SUSPENDED -> "정지";
            case DORMANT -> "휴면";
            case LOCKED -> "잠금";
            default -> status.name();
        };
    }
}