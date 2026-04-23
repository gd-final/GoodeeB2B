package com.goodee.b2b.member;

import com.goodee.b2b.security.UserSessionControlService;
import com.goodee.b2b.utils.ApiResponseDto;
import com.goodee.b2b.utils.notification.NotificationResponseDto;
import com.goodee.b2b.utils.notification.NotificationService;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
@Slf4j
@RequiredArgsConstructor
public class MemberSanctionService {

    private final NotificationService notificationS;
    private final UserSessionControlService sessionControlS;

    private final MemberSanctionRepository sanctionR;
    private final SanctionHistoryRepository sanctionHistoryR;
    private final MemberRepository memberR;
    private final AuthorityRepository authR;
    private final MemberAuthorityRepository authorityR;
    private final MemberHistoryRepository historyR;

    @Transactional
    public MemberSanction getTargetRow(Long memberId){
        MemberSanction sanction;
        Optional<MemberSanction> optSanction = sanctionR.findByMemberId(memberId);
        if (optSanction.isEmpty()) {
            sanction = MemberSanction.builder()
                    .member(memberR.getReferenceById(memberId))
                    .warningCount(0)
                    .buyerFault(0)
                    .sellerFault(0)
                    .suspendDays(0).build();
            sanctionR.save(sanction);
        }
        else sanction = optSanction.get();

        return sanction;
    }

    @Transactional
    public ResponseEntity<ApiResponseDto> warningPenalty(MemberSanctionRequestDto requestDto) {

        SanctionLevel sanctionLevel = requestDto.getSanctionLevel();

        MemberSanction sanction = getTargetRow(requestDto.getTargetMemberId());
        sanction.setWarningCount(sanction.getWarningCount() + 1);
        sanctionR.save(sanction);

        SanctionHistory sanctionHistory = SanctionHistory.builder()
                .sanction(sanction)
                .sanctionLevel(sanctionLevel)
                .reason(requestDto.getReason())
                .complained(false)
                .decider(memberR.getReferenceById(requestDto.getAdminMemberId()))
                .reason(requestDto.getReason())
                .build();

        MemberHistory memberHistory = MemberHistory.builder()
                .target(requestDto.getTargetMember())
                .targetColumn("status")
                .beforeValue(MemberStatus.ACTIVE.name())
                .afterValue(MemberStatus.ACTIVE.name())
                .propose(MemberStatus.GRANTED)
                .description("경고 조치: 경고 " + sanction.getWarningCount() + "회")
                .build();

        historyR.save(memberHistory);
        sanctionHistoryR.save(sanctionHistory);

        sendNotification(requestDto);

        return ResponseEntity.ok(ApiResponseDto.builder().success(true).message("경고 제재 적용 및 알림 성공").build());
    }

    @Transactional
    public ResponseEntity<ApiResponseDto> onlyTargetPenalty(MemberSanctionRequestDto requestDto){
        SanctionLevel sanctionLevel = requestDto.getSanctionLevel();
        MemberSanction sanction = getTargetRow(requestDto.getTargetMemberId());

        boolean buyer = false;
        boolean seller = false;

        if ("BUYER".equals(requestDto.getFaultPosition())) {
            sanction.setBuyerFault(sanction.getBuyerFault() + 1);
            buyer = true;
        } else if ("SELLER".equals(requestDto.getFaultPosition())) {
            sanction.setSellerFault(sanction.getSellerFault() + 1);
            seller = true;
        }

        String[] sanctions = sanctionLevel.name().split("_");
        boolean isDays;
        int days = 0;
        try {
            days = Integer.parseInt(sanctions[2]);
            isDays = true;
        }
        catch (NumberFormatException e){
            isDays = false;
        }
        if(isDays){
            if(buyer){
                days = sanction.getBuyerFault() > 3 ? days + 30 : days;
                sanction.setSuspendDays(sanction.getSuspendDays() + days);
            } else if (seller) {
                days = sanction.getSellerFault() > 3 ? days + 30 : days;
                sanction.setSuspendDays(sanction.getSuspendDays() + days);
            }
            SanctionHistory sanctionHistory = SanctionHistory.builder()
                    .sanction(sanction)
                    .sanctionLevel(sanctionLevel)
                    .faultPosition(buyer ? "구매자" : "판매자")
                    .complained(false)
                    .decider(memberR.getReferenceById(requestDto.getAdminMemberId()))
                    .reason(requestDto.getReason())
                    .build();
            if(sanction.getSuspendDays() > 730){
                 sanctionHistory.setReleaseDate(LocalDateTime.MAX);
                 sanctionHistory.setReason(requestDto.getReason()+" / 누적 정지일 730일 초과");
            }
            else {
                sanctionHistory.setReleaseDate(LocalDateTime.now().plusDays(days));
                sanctionHistory.setReason(requestDto.getReason());
            }
            Member member = requestDto.getTargetMember();
            member.setStatus(MemberStatus.SUSPENDED);

            MemberHistory memberHistory = MemberHistory.builder()
                    .target(requestDto.getTargetMember())
                    .targetColumn("status")
                    .beforeValue(MemberStatus.ACTIVE.name())
                    .afterValue(MemberStatus.SUSPENDED.name())
                    .propose(MemberStatus.GRANTED)
                    .description("신고로 인한 제재")
                    .build();

            memberR.save(member);
            historyR.save(memberHistory);
            sanctionR.save(sanction);
            sanctionHistoryR.save(sanctionHistory);
        }
        else {
            String revokeAuth = sanctions[2];
            List<MemberAuthority> memberAuthorities = authorityR.findByMember(requestDto.getTargetMember());
            String beforeAuthorityName = memberAuthorities.getFirst().getAuthority().getAuthorityName();
            String authorityName = memberAuthorities.getFirst().getAuthority().getAuthorityName();
            if("FULL_RIGHT".equals(authorityName)){
                authorityName = "BUYER".equals(revokeAuth) ? "SELLER" : "BUYER";
            }
            else{
                authorityName = "VIEWER";
            }
            Authority authority = authR.findByauthorityName(authorityName).orElseThrow(() -> new EntityNotFoundException("잘못된 권한 값 부여"));
            MemberAuthority memberAuthority = MemberAuthority.builder()
                    .id(memberAuthorities.getFirst().getId())
                    .authority(authority)
                    .member(requestDto.getTargetMember())
                    .build();

            SanctionHistory sanctionHistory = SanctionHistory.builder()
                    .sanction(sanction)
                    .sanctionLevel(sanctionLevel)
                    .revokeAuth("BUYER".equals(revokeAuth) ? "구매자" : "판매자")
                    .faultPosition("BUYER".equals(revokeAuth) ? "구매자" : "판매자")
                    .complained(false)
                    .decider(memberR.getReferenceById(requestDto.getAdminMemberId()))
                    .reason(requestDto.getReason())
                    .build();

            MemberHistory memberHistory = MemberHistory.builder()
                    .target(requestDto.getTargetMember())
                    .targetColumn("authority")
                    .beforeValue(beforeAuthorityName)
                    .afterValue(authorityName)
                    .propose(MemberStatus.GRANTED)
                    .description("신고로 인한 제재")
                    .build();

            historyR.save(memberHistory);
            sanctionHistoryR.save(sanctionHistory);
            authorityR.save(memberAuthority);
        }

        sendNotification(requestDto);
        return ResponseEntity.ok(ApiResponseDto.builder().success(true).message("개인 제재 적용 및 알림 성공").build());
    }

    @Transactional
    public ResponseEntity<ApiResponseDto> allPenalty(MemberSanctionRequestDto requestDto){
        SanctionLevel sanctionLevel = requestDto.getSanctionLevel();

        Member targetMember = requestDto.getTargetMember();
        boolean isParents = targetMember.getParentsEmail() == null;
        // 부모 계정이 xxx인 거 찾아오기
        List<Member> members = memberR.findAllByParentsEmail(isParents ? targetMember.getEmail() : targetMember.getParentsEmail());
        // 내가 부모면 나도 포함
        if(isParents) members.add(targetMember);
        // 내가 자식이면 부모 데려와
        else members.add(memberR.findByEmail(targetMember.getParentsEmail()).orElseThrow());

        // 전체
        List<MemberSanction> sanctionOfMembers = members.stream()
                .map(member -> getTargetRow(member.getId()))
                .toList();

        // 기준
        MemberSanction targetSanction = sanctionOfMembers.stream()
                .filter(memberSanction -> memberSanction.getMember().equals(requestDto.getTargetMember()))
                .findFirst()
                .orElse(null);


        boolean buyer = false;
        boolean seller = false;

        if ("BUYER".equals(requestDto.getFaultPosition())) {
            targetSanction.setBuyerFault(targetSanction.getBuyerFault() + 1);
            buyer = true;
        } else if ("SELLER".equals(requestDto.getFaultPosition())) {
            targetSanction.setSellerFault(targetSanction.getSellerFault() + 1);
            seller = true;
        }

        String[] sanctions = sanctionLevel.name().split("_");
        boolean isDays;
        int days = 0;
        try {
            days = Integer.parseInt(sanctions[2]);
            isDays = true;
        }
        catch (NumberFormatException e){
            isDays = false;
        }
        for(MemberSanction sanction : sanctionOfMembers){
            Member member = sanction.getMember();
            if(isDays){

                if(buyer){
                    sanction.setSuspendDays(sanction.getSuspendDays() + days);
                } else if (seller) {
                    sanction.setSuspendDays(sanction.getSuspendDays() + days);
                }
                SanctionHistory sanctionHistory = SanctionHistory.builder()
                        .sanction(sanction)
                        .sanctionLevel(sanctionLevel)
                        .complained(false)
                        .decider(memberR.getReferenceById(requestDto.getAdminMemberId()))
                        .reason(requestDto.getReason())
                        .build();
                if(sanction.getSuspendDays() > 730){
                    sanctionHistory.setReleaseDate(LocalDateTime.MAX);
                    sanctionHistory.setReason(requestDto.getReason()+" / 누적 정지일 730일 초과");
                }
                else {
                    sanctionHistory.setReleaseDate(LocalDateTime.now().plusDays(days));
                    sanctionHistory.setReason(requestDto.getReason());
                }
                member.setStatus(MemberStatus.SUSPENDED);

                MemberHistory memberHistory = MemberHistory.builder()
                        .target(member)
                        .targetColumn("status")
                        .beforeValue(MemberStatus.ACTIVE.name())
                        .afterValue(MemberStatus.SUSPENDED.name())
                        .propose(MemberStatus.GRANTED)
                        .description("신고로 인한 제재")
                        .build();

                memberR.save(member);
                historyR.save(memberHistory);
                sanctionR.save(sanction);
                sanctionHistoryR.save(sanctionHistory);
            }
            else {
                String revokeAuth = sanctions[2];
                List<MemberAuthority> memberAuthorities = authorityR.findByMember(member);
                String beforeAuthorityName = memberAuthorities.getFirst().getAuthority().getAuthorityName();
                String authorityName = memberAuthorities.getFirst().getAuthority().getAuthorityName();
                if("FULL_RIGHT".equals(authorityName)){
                    authorityName = "BUYER".equals(revokeAuth) ? "SELLER" : "BUYER";
                }
                else{
                    authorityName = "VIEWER";
                }
                Authority authority = authR.findByauthorityName(authorityName).orElseThrow(() -> new EntityNotFoundException("잘못된 권한 값 부여"));
                MemberAuthority memberAuthority = MemberAuthority.builder()
                        .id(memberAuthorities.getFirst().getId())
                        .authority(authority)
                        .member(member)
                        .build();

                SanctionHistory sanctionHistory = SanctionHistory.builder()
                        .sanction(sanction)
                        .sanctionLevel(sanctionLevel)
                        .revokeAuth("BUYER".equals(revokeAuth) ? "구매자" : "판매자")
                        .faultPosition("BUYER".equals(revokeAuth) ? "구매자" : "판매자")
                        .complained(false)
                        .decider(memberR.getReferenceById(requestDto.getAdminMemberId()))
                        .reason(requestDto.getReason())
                        .build();

                MemberHistory memberHistory = MemberHistory.builder()
                        .target(member)
                        .targetColumn("authority")
                        .beforeValue(beforeAuthorityName)
                        .afterValue(authorityName)
                        .propose(MemberStatus.GRANTED)
                        .description("신고로 인한 제재")
                        .build();

                historyR.save(memberHistory);
                sanctionHistoryR.save(sanctionHistory);
                authorityR.save(memberAuthority);
            }
            requestDto.setTargetMember(member);
            sendNotification(requestDto);
        }

        return ResponseEntity.ok(ApiResponseDto.builder().success(true).message("전체 제재 적용 및 알림 성공").build());
    }

    @Transactional
    public ResponseEntity<ApiResponseDto> adminPenalty(MemberSanctionRequestDto requestDto){
        sendNotification(requestDto);
        return ResponseEntity.ok(ApiResponseDto.builder().success(true).message("관리자 제재 적용 및 알림 성공").build());
    }

    @Transactional
    public void sendNotification(MemberSanctionRequestDto requestDto){
        SanctionLevel sanctionLevel = requestDto.getSanctionLevel();
        String target = requestDto.getTargetMember().equals(requestDto.getReporterMember()) ? "신고자" : "신고 대상자";
        String content = "신고 처리 결과\n제재 대상자: " + target + "\n" + "제재 수위: " + sanctionLevel.getDescription() + "\n사유: " + requestDto.getReason();
        // 알림 보내기
        NotificationResponseDto notificationResponseDto = NotificationResponseDto.builder()
                .type("개인")
                .title("신고 결과 알림")
                .content(content)
                .scope("TARGET")
                .linkUrl(null)
                .important(false)
                .targetEmail(requestDto.getReporterMember().getEmail())
                .build();
        notificationS.notifyUser(notificationResponseDto);

        // 신고자가 제재 당하면 중복 발송 방지
        if(!"신고자".equals(target)){
            String title = "신고 접수 알림";
            notificationResponseDto.setTargetEmail(requestDto.getTargetMember().getEmail());
            notificationResponseDto.setContent(content);
            notificationS.notifyUser(notificationResponseDto);
        }
        // 단순 경고는 로그아웃 안시켜
        if(requestDto.getSanctionLevel().equals(SanctionLevel.WARNING)) return;
        sessionControlS.expireUserSessions(requestDto.getTargetMember().getEmail());
    }

    @Transactional
    // 정지 기간 지나서 상태 값 되돌리기(스케줄러에서 호출)
    public void releaseSuspendStatus(){
        List<SanctionHistory> allReleaseDateAfterNow = sanctionHistoryR.findAllReleaseDateAfterNow();
        allReleaseDateAfterNow.forEach(sh -> {
            // 1. 회원 상태 변경
            Member member = sh.getSanction().getMember();
            member.setStatus(MemberStatus.ACTIVE);

            // 2. 징계 기록 처리 완료 표시 (재조회 방지)
            sh.setComplained(true);

            // 3. 히스토리에 남기기
            MemberHistory memberHistory = MemberHistory.builder()
                    .target(member)
                    .targetColumn("status")
                    .beforeValue(MemberStatus.SUSPENDED.name())
                    .afterValue(MemberStatus.ACTIVE.name())
                    .propose(MemberStatus.GRANTED)
                    .description("정지 기간 만료로 해제")
                    .build();

            historyR.save(memberHistory);
            memberR.save(member);
            sanctionHistoryR.save(sh);
        });


    }


    // 추가

    @Transactional
    public ResponseEntity<Map<String, Object>> releaseSanction(Long historyId, Member adminMember) {

        SanctionHistory sh = sanctionHistoryR.findById(historyId)
                .orElseThrow(() -> new EntityNotFoundException("제재 이력을 찾을 수 없습니다."));

        if (sh.isComplained()) {
            return ResponseEntity.ok(Map.of(
                    "success", false,
                    "message", "이미 해제된 제재입니다."
            ));
        }

        MemberSanction sanction = sh.getSanction();
        Member targetMember = sanction.getMember();
        SanctionLevel level = sh.getSanctionLevel();

        switch (getSanctionCategory(level)) {
            case WARNING -> releaseWarning(sanction);
            case SUSPEND, SUSPEND_FOREVER -> releaseSuspend(sh, sanction, targetMember);
            case REVOKE -> releaseRevoke(sh, targetMember);
        }

        sh.setComplained(true);
        sanctionHistoryR.save(sh);
        sanctionR.save(sanction);
        memberR.save(targetMember);

        sendReleaseNotification(targetMember, level);

        return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "제재가 해제되었습니다."
        ));
    }

// ──────────────────────────────────────
// 수위별 복구 로직
// ──────────────────────────────────────

    /** 경고 해제: warningCount -1 */
    private void releaseWarning(MemberSanction sanction) {
        sanction.setWarningCount(Math.max(0, sanction.getWarningCount() - 1));
    }

    /** 정지 해제: 일수/귀책 차감 + 다른 진행중 정지 없을 때만 status ACTIVE */
    private void releaseSuspend(SanctionHistory sh, MemberSanction sanction, Member target) {
        int days = parseDays(sh.getSanctionLevel());
        sanction.setSuspendDays(Math.max(0, sanction.getSuspendDays() - days));

        if ("구매자".equals(sh.getFaultPosition())) {
            sanction.setBuyerFault(Math.max(0, sanction.getBuyerFault() - 1));
        } else if ("판매자".equals(sh.getFaultPosition())) {
            sanction.setSellerFault(Math.max(0, sanction.getSellerFault() - 1));
        }

        boolean hasOtherActiveSuspend = sanctionHistoryR.findAllHistoryByMemberId(target.getId())
                .stream()
                .filter(h -> !h.getId().equals(sh.getId()))
                .filter(h -> !h.isComplained())
                .anyMatch(h -> isSuspendLevel(h.getSanctionLevel()));

        if (!hasOtherActiveSuspend) {
            target.setStatus(MemberStatus.ACTIVE);

            MemberHistory mh = MemberHistory.builder()
                    .target(target)
                    .targetColumn("status")
                    .beforeValue(MemberStatus.SUSPENDED.name())
                    .afterValue(MemberStatus.ACTIVE.name())
                    .propose(MemberStatus.GRANTED)
                    .description("관리자 제재 해제")
                    .build();
            historyR.save(mh);
        }
    }

    /** 권한 회수 해제: MemberHistory의 최신 authority 변경 이력에서 beforeValue로 복구 */
    private void releaseRevoke(SanctionHistory sh, Member target) {
        MemberHistory lastAuth = historyR
                .findTopByTargetIdAndTargetColumnAndProposeOrderByCreatedDesc(
                        target.getId(), "authority", MemberStatus.GRANTED)
                .orElse(null);

        if (lastAuth == null) {
            log.warn("권한 복구 불가: MemberHistory authority 기록 없음 (memberId={})", target.getId());
            return;
        }

        String beforeAuth = lastAuth.getBeforeValue();
        Authority auth = authR.findByauthorityName(beforeAuth)
                .orElseThrow(() -> new EntityNotFoundException("복구할 권한이 없습니다: " + beforeAuth));

        List<MemberAuthority> memberAuths = authorityR.findByMember(target);
        if (memberAuths.isEmpty()) {
            log.warn("MemberAuthority 없음 (memberId={})", target.getId());
            return;
        }

        MemberAuthority current = memberAuths.getFirst();
        MemberAuthority updated = MemberAuthority.builder()
                .id(current.getId())
                .authority(auth)
                .member(target)
                .build();
        authorityR.save(updated);

        MemberHistory mh = MemberHistory.builder()
                .target(target)
                .targetColumn("authority")
                .beforeValue(lastAuth.getAfterValue())
                .afterValue(beforeAuth)
                .propose(MemberStatus.GRANTED)
                .description("관리자 제재 해제로 권한 복구")
                .build();
        historyR.save(mh);
    }

// ──────────────────────────────────────
// 유틸
// ──────────────────────────────────────

    private enum SanctionCategory { WARNING, SUSPEND, SUSPEND_FOREVER, REVOKE }

    private SanctionCategory getSanctionCategory(SanctionLevel level) {
        if (level == SanctionLevel.WARNING) return SanctionCategory.WARNING;
        if (level == SanctionLevel.SUSPEND_FOREVER) return SanctionCategory.SUSPEND_FOREVER;
        if (level.name().startsWith("SUSPEND_")) return SanctionCategory.SUSPEND;
        if (level.name().startsWith("REVOKE_")) return SanctionCategory.REVOKE;
        return SanctionCategory.WARNING;
    }

    private boolean isSuspendLevel(SanctionLevel level) {
        return level == SanctionLevel.SUSPEND_FOREVER || level.name().startsWith("SUSPEND_");
    }

    /** SUSPEND_TARGET_7 → 7, 기타 → 0 */
    private int parseDays(SanctionLevel level) {
        if (level == SanctionLevel.SUSPEND_FOREVER) return 0;
        try {
            String[] parts = level.name().split("_");
            return Integer.parseInt(parts[parts.length - 1]);
        } catch (Exception e) {
            return 0;
        }
    }

    private void sendReleaseNotification(Member target, SanctionLevel level) {
        String content = "관리자에 의해 제재가 해제되었습니다.\n대상 수위: " + level.getDescription();
        NotificationResponseDto dto = NotificationResponseDto.builder()
                .type("개인")
                .title("제재 해제 알림")
                .content(content)
                .scope("TARGET")
                .linkUrl(null)
                .important(false)
                .targetEmail(target.getEmail())
                .build();
        notificationS.notifyUser(dto);
    }


}
