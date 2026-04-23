package com.goodee.b2b.settlement.service;

import com.goodee.b2b.member.Member;
import com.goodee.b2b.member.MemberRepository;
import com.goodee.b2b.settlement.dto.DisputeApproveRequestDto;
import com.goodee.b2b.settlement.dto.DisputeRejectRequestDto;
import com.goodee.b2b.settlement.dto.SettlementDisputeDto;
import com.goodee.b2b.settlement.entity.Settlement;
import com.goodee.b2b.settlement.entity.SettlementDispute;
import com.goodee.b2b.settlement.enums.DisputeStatus;
import com.goodee.b2b.settlement.enums.SettlementStatus;
import com.goodee.b2b.settlement.repository.SettlementDisputeRepository;
import com.goodee.b2b.settlement.repository.SettlementRepository;
import com.goodee.b2b.utils.exception.exs.AccessDeniedException;
import com.goodee.b2b.utils.notification.NotificationResponseDto;
import com.goodee.b2b.utils.notification.NotificationService;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class SettlementDisputeService {

    private final SettlementDisputeRepository disputeRepository;
    private final SettlementRepository settlementRepository;
    private final MemberRepository memberRepository;
    private final NotificationService notificationService;

    @Transactional
    public void createDispute(Long settlementId, Long memberId, String reason) {
        Settlement settlement = settlementRepository.findById(settlementId)
                .orElseThrow(() -> new EntityNotFoundException("정산 내역을 찾을 수 없습니다."));

        if (settlement.getSettlementStatus() != SettlementStatus.PROCESSING) {
            throw new IllegalStateException("처리중 상태에서만 이의신청이 가능합니다.");
        }

        // 접근 권한 확인 — 본인 or 부모 계정
        Member member = memberRepository.findById(memberId)
                .orElseThrow(() -> new EntityNotFoundException("회원을 찾을 수 없습니다."));

        Long settlementSellerId = settlement.getSeller().getId();
        boolean isOwner = settlementSellerId.equals(memberId);
        boolean isParentOf = member.getParentsEmail() == null
                && settlement.getSeller().getParentsEmail() != null
                && settlement.getSeller().getParentsEmail().equals(member.getEmail());

        if (!isOwner && !isParentOf) {
            throw new AccessDeniedException("접근 권한이 없습니다.");
        }

        // 진행 중인 이의신청 확인
        if (disputeRepository.existsBySettlementIdAndDisputeStatusIn(
                settlementId, List.of(DisputeStatus.REQUESTED, DisputeStatus.REVIEWING))) {
            throw new IllegalStateException("이미 이의신청이 진행 중입니다. 검토 완료 후 재신청해 주세요.");
        }

        // 승인된 이의신청 확인
        if (disputeRepository.existsBySettlementIdAndDisputeStatusIn(
                settlementId, List.of(DisputeStatus.APPLIED))) {
            throw new IllegalStateException("이미 처리 완료된 이의신청이 있습니다.");
        }

        // 이의신청 생성 — seller는 실제 settlement 소유자로 세팅
        Member seller = settlement.getSeller();
        disputeRepository.save(new SettlementDispute(settlement, seller, reason));

        settlement.setSettlementStatus(SettlementStatus.DISPUTED);
        settlementRepository.save(settlement);


        // 관리자 전체에게 이의신청 접수 알림
        String yearMonthStr = formatYearMonth(settlement.getSettlementDate());
        String linkUrl = "/admin/settlement/" + getParentSellerId(seller)
                + "?yearMonth=" + yearMonthStr;

        notifyAllAdmins(
                member.getEmail(),
                "SETTLEMENT", "정산 이의신청 접수",
                seller.getName() + " 판매자가 정산에 이의신청을 했습니다. 사유: " + reason,
                linkUrl
        );
    }

    public List<SettlementDisputeDto> getDisputes(Long settlementId) {
        return disputeRepository.findBySettlementIdOrderByCreatedAtDesc(settlementId)
                .stream()
                .map(d -> new SettlementDisputeDto(
                        d.getId(),
                        null,
                        null,
                        null,
                        d.getDisputeReason(),
                        d.getDisputeStatus(),
                        d.getCreatedAt(),
                        d.getAdminMemo(),
                        d.getResolvedAt()
                ))
                .toList();
    }

    @Transactional
    public void approveDispute(DisputeApproveRequestDto req) {
        SettlementDispute dispute = disputeRepository.findById(req.getDisputeId())
                .orElseThrow(() -> new EntityNotFoundException("이의신청을 찾을 수 없습니다."));

        if (dispute.getDisputeStatus() != DisputeStatus.REQUESTED
                && dispute.getDisputeStatus() != DisputeStatus.REVIEWING) {
            throw new IllegalStateException("처리 가능한 상태가 아닙니다.");
        }

        Settlement settlement = settlementRepository.findById(req.getSettlementId())
                .orElseThrow(() -> new EntityNotFoundException("정산 내역을 찾을 수 없습니다."));

        dispute.setDisputeStatus(DisputeStatus.APPLIED);
        dispute.setAdminMemo(req.getAdjustmentMemo());
        dispute.setResolvedAt(LocalDateTime.now());
        disputeRepository.save(dispute);

        settlement.setAdjustmentAmount(settlement.getAdjustmentAmount() + req.getAdjustmentAmount());
        settlement.setAdjustmentMemo(req.getAdjustmentMemo());
        settlement.setAdjustedAt(LocalDateTime.now());
        settlement.setSettlementStatus(SettlementStatus.PROCESSING);
        settlementRepository.save(settlement);

        Member seller = dispute.getSeller();
        int adjAmount = req.getAdjustmentAmount();
        String sign = adjAmount >= 0 ? "+" : "";
        notificationService.notifyUser(
                buildNotice("ADMIN", seller.getEmail(),
                        "SETTLEMENT", "이의신청 승인",
                        "이의신청이 승인되어 정산 금액이 조정되었습니다. 조정 금액: "
                                + sign + String.format("%,d", adjAmount) + "원",
                        "/mypage/settlement/" + settlement.getId())
        );

        log.info("이의신청 승인 - disputeId: {}, settlementId: {}, adjustmentAmount: {}",
                dispute.getId(), settlement.getId(), req.getAdjustmentAmount());
    }

    @Transactional
    public void rejectDispute(DisputeRejectRequestDto req) {
        SettlementDispute dispute = disputeRepository.findById(req.getDisputeId())
                .orElseThrow(() -> new EntityNotFoundException("이의신청을 찾을 수 없습니다."));

        if (dispute.getDisputeStatus() != DisputeStatus.REQUESTED
                && dispute.getDisputeStatus() != DisputeStatus.REVIEWING) {
            throw new IllegalStateException("처리 가능한 상태가 아닙니다.");
        }

        Settlement settlement = settlementRepository.findById(req.getSettlementId())
                .orElseThrow(() -> new EntityNotFoundException("정산 내역을 찾을 수 없습니다."));

        dispute.setDisputeStatus(DisputeStatus.REJECTED);
        dispute.setAdminMemo(req.getRejectReason());
        dispute.setResolvedAt(LocalDateTime.now());
        disputeRepository.save(dispute);

        settlement.setSettlementStatus(SettlementStatus.PROCESSING);
        settlementRepository.save(settlement);

        // 판매자에게 이의신청 반려 알림
        Member seller = dispute.getSeller();
        notificationService.notifyUser(
                buildNotice("ADMIN", seller.getEmail(),
                        "SETTLEMENT", "이의신청 반려",
                        "이의신청이 반려되었습니다. 사유: " + req.getRejectReason(),
                        "/mypage/settlement/" + settlement.getId())
        );

        log.info("이의신청 거절 - disputeId: {}, settlementId: {}", dispute.getId(), settlement.getId());
    }

    @Transactional
    public void reviewDispute(Long disputeId) {
        SettlementDispute dispute = disputeRepository.findById(disputeId)
                .orElseThrow(() -> new EntityNotFoundException("이의신청을 찾을 수 없습니다."));

        if (dispute.getDisputeStatus() != DisputeStatus.REQUESTED) {
            throw new IllegalStateException("신청 상태에서만 검토 시작이 가능합니다.");
        }

        dispute.setDisputeStatus(DisputeStatus.REVIEWING);
        disputeRepository.save(dispute);

        Member seller = dispute.getSeller();
        notificationService.notifyUser(
                buildNotice("ADMIN", seller.getEmail(),
                        "SETTLEMENT", "이의신청 검토 시작",
                        "제출하신 이의신청을 관리자가 검토하기 시작했습니다.",
                        "/mypage/settlement/" + dispute.getSettlement().getId())
        );
    }


    // 관리자 알림 보낼 때 쓸 yearMonth 포맷
    private String formatYearMonth(LocalDateTime settlementDate) {
        return String.format("%d-%02d",
                settlementDate.getYear(), settlementDate.getMonthValue());
    }

    // 정산 주인이 자식 계정이면 부모 ID, 부모 계정이면 자기 ID (관리자 URL용)
    private Long getParentSellerId(Member seller) {
        if (seller.getParentsEmail() == null) {
            return seller.getId();
        }
        return memberRepository.findByEmail(seller.getParentsEmail())
                .map(Member::getId)
                .orElse(seller.getId());
    }

    // 알림 빌더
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

    // 관리자 전체에게 알림
    private void notifyAllAdmins(String writerEmail,
                                 String type,
                                 String title,
                                 String content,
                                 String linkUrl) {
        memberRepository.findAllAdmins()
                .forEach(admin -> notificationService.notifyUser(
                        buildNotice(writerEmail, admin.getEmail(), type, title, content, linkUrl)
                ));
    }


    /**
     * 매월 1일 00:00 - 지난 달 PENDING 정산을 PROCESSING으로 전환
     * QuartzRunningService에서 호출
     */
    @Transactional
    public void processPendingSettlements() {
        YearMonth lastMonth = YearMonth.now().minusMonths(1);
        LocalDateTime start = lastMonth.atDay(1).atStartOfDay();
        LocalDateTime end = lastMonth.atEndOfMonth().atTime(23, 59, 59);

        List<Settlement> targets = settlementRepository
                .findBySettlementStatusInAndSettlementDateBetween(
                        List.of(SettlementStatus.PENDING), start, end);

        log.info("정산 처리중 전환 시작 - 대상: {}건 ({}월)", targets.size(), lastMonth);

        for (Settlement s : targets) {
            s.setSettlementStatus(SettlementStatus.PROCESSING);
        }
        settlementRepository.saveAll(targets);

        log.info("정산 처리중 전환 완료 - {}건", targets.size());
    }

    /**
     * 매월 10일 00:00 - 지난 달 PROCESSING/DISPUTED 정산을 COMPLETED로 전환
     * - 미처리 이의신청(REQUESTED, REVIEWING)은 REJECTED로 자동 처리
     * - 판매자에게 완료 알림 전송
     * QuartzRunningService에서 호출
     */
    @Transactional
    public void completeProcessingSettlements() {
        YearMonth lastMonth = YearMonth.now().minusMonths(1);
        LocalDateTime start = lastMonth.atDay(1).atStartOfDay();
        LocalDateTime end = lastMonth.atEndOfMonth().atTime(23, 59, 59);

        List<Settlement> targets = settlementRepository
                .findBySettlementStatusInAndSettlementDateBetween(
                        List.of(SettlementStatus.PROCESSING, SettlementStatus.DISPUTED),
                        start, end);

        log.info("정산 완료 전환 시작 - 대상: {}건 ({}월)", targets.size(), lastMonth);

        // 1. 미처리 dispute 일괄 REJECTED
        List<Long> settlementIds = targets.stream().map(Settlement::getId).toList();
        if (!settlementIds.isEmpty()) {
            List<SettlementDispute> pendingDisputes = disputeRepository
                    .findBySettlementIdInAndDisputeStatusIn(
                            settlementIds,
                            List.of(DisputeStatus.REQUESTED, DisputeStatus.REVIEWING));

            for (SettlementDispute d : pendingDisputes) {
                d.setDisputeStatus(DisputeStatus.REJECTED);
                d.setAdminMemo("정산 완료 기한 경과로 자동 반려");
                d.setResolvedAt(LocalDateTime.now());
            }
            disputeRepository.saveAll(pendingDisputes);
            log.info("미처리 이의신청 자동 반려 - {}건", pendingDisputes.size());
        }

        // 2. 정산 완료 + 알림
        for (Settlement s : targets) {
            s.setSettlementStatus(SettlementStatus.COMPLETED);

            Member seller = s.getSeller();
            notificationService.notifyUser(
                    buildNotice("SYSTEM", seller.getEmail(),
                            "SETTLEMENT", "정산 완료",
                            lastMonth.getYear() + "년 " + lastMonth.getMonthValue() + "월 정산이 완료되었습니다.",
                            "/mypage/settlement/" + s.getId())
            );
        }
        settlementRepository.saveAll(targets);

        log.info("정산 완료 전환 완료 - {}건", targets.size());
    }
}