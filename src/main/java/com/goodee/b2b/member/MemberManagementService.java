package com.goodee.b2b.member;

import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@Slf4j
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MemberManagementService {

    private final MemberRepository memberR;
    private final SanctionHistoryRepository historyR;
    private final MemberAuthorityRepository memberAuthorityR;
    private final MemberSanctionRepository sanctionR;

    // 회원 목록
    public Page<MemberListDto> searchMembers(MemberSearchDto dto, Pageable pageable) {
        if (dto.getMemberId() != null) {
            dto.setMemberId(resolveParentId(dto.getMemberId()));
        }
        return memberR.searchMembers(dto, pageable).map(MemberListDto::from);
    }

    private Long resolveParentId(Long memberId) {
        Member m = memberR.findById(memberId).orElse(null);
        if (m == null || m.getParentsEmail() == null) {
            return memberId;
        }
        return memberR.findByEmail(m.getParentsEmail())
                .map(Member::getId)
                .orElse(memberId);
    }

    // 제재 이력 피드
    public Page<SanctionFeedDto> getRecentSanctions(Pageable pageable) {
        return historyR.findAllWithMember(pageable).map(SanctionFeedDto::from);
    }

    // 제재 이력 모달용
    public List<SanctionHistoryDto> getSanctionHistory(Long memberId) {
        return historyR.findAllHistoryByMemberId(memberId).stream()
                .map(SanctionHistoryDto::from)
                .toList();
    }

    // 회원 상세
    public MemberDetailDto getMemberDetail(Long memberId) {

        Long parentId = resolveParentId(memberId);

        Member m = memberR.findById(parentId)
                .orElseThrow(() -> new EntityNotFoundException("회원을 찾을 수 없습니다."));

        // 권한
        String authorityName = memberAuthorityR.findByMember(m).stream()
                .findFirst()
                .map(ma -> ma.getAuthority() != null ? ma.getAuthority().getAuthorityName() : null)
                .orElse(null);

        // 등급
        String buyerGradeName  = m.getBuyerGrade()  != null ? m.getBuyerGrade().getGradeName()  : null;
        String sellerGradeName = m.getSellerGrade() != null ? m.getSellerGrade().getGradeName() : null;

        // 자식 계정
        List<ChildMemberDto> children = memberR.findAllByParentsEmail(m.getEmail()).stream()
                .map(child -> {
                    String childAuth = memberAuthorityR.findByMember(child).stream()
                            .findFirst()
                            .map(ma -> ma.getAuthority() != null ? ma.getAuthority().getAuthorityName() : null)
                            .orElse(null);
                    return ChildMemberDto.from(child, childAuth);
                })
                .toList();

        // 부모+자식 ID 목록
        List<Long> memberIds = new ArrayList<>();
        memberIds.add(parentId);
        children.forEach(c -> memberIds.add(c.getId()));

        // 제재 이력 (부모+자식 통합, 최신순)
        List<SanctionHistoryDto> histories = historyR
                .findAllByMemberIds(memberIds)
                .stream()
                .map(SanctionHistoryDto::from)
                .toList();


        // 계정별 제재 카운트 수집 + 전체 합산
        Map<Long, SanctionCountDto> countByMember = new HashMap<>();

        // 부모
        MemberSanction parentSanction = sanctionR.findByMemberId(parentId).orElse(null);
        countByMember.put(parentId, SanctionCountDto.from(parentSanction));

        // 자식들
        for (ChildMemberDto child : children) {
            MemberSanction cs = sanctionR.findByMemberId(child.getId()).orElse(null);
            countByMember.put(child.getId(), SanctionCountDto.from(cs));
        }

        // 전체 합산 (기본 표시용)
        int totalWarning = countByMember.values().stream().mapToInt(SanctionCountDto::getWarningCount).sum();
        int totalSuspend = countByMember.values().stream().mapToInt(SanctionCountDto::getSuspendDays).sum();
        int totalBuyerF  = countByMember.values().stream().mapToInt(SanctionCountDto::getBuyerFault).sum();
        int totalSellerF = countByMember.values().stream().mapToInt(SanctionCountDto::getSellerFault).sum();

        return MemberDetailDto.builder()
                .id(m.getId())
                .name(m.getName())
                .email(m.getEmail())
                .bizNo(m.getBizNo())
                .bizName(m.getBizName())
                .bizSector(m.getBizSector())
                .bizCeo(m.getBizCeo())
                .bizAddress(m.getBizAddress())
                .bizTel(m.getBizTel())
                .managerName(m.getManagerName())
                .managerPhone(m.getManagerPhone())
                .nation(m.getNation())
                .status(m.getStatus())
                .created(m.getCreated())
                .updated(m.getUpdated())
                .authorityName(authorityName)
                .buyerGradeName(buyerGradeName)
                .sellerGradeName(sellerGradeName)
                .childMembers(children)
                .sanctionHistories(histories)
                .warningCount(totalWarning)
                .suspendDays(totalSuspend)
                .buyerFault(totalBuyerF)
                .sellerFault(totalSellerF)
                .sanctionCountByMember(countByMember)
                .build();
    }
}