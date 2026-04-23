package com.goodee.b2b.settlement.service;

import com.goodee.b2b.member.Member;
import com.goodee.b2b.member.MemberRepository;
import com.goodee.b2b.utils.exception.exs.AccessDeniedException;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * 정산 관련 권한 및 계층 관리 서비스
 * - 부모/자식 권한 체크 로직을 한 곳으로 통합
 * - 접근 가능한 판매자 ID 목록 관리
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class SettlementPermissionService {

    private final MemberRepository memberRepository;

    /**
     * 회원의 권한 유형
     */
    public enum MemberType {
        PARENT,     // 부모 계정 (자신 + 모든 자식 접근 가능)
        CHILD       // 자식 계정 (자신만 접근 가능)
    }

    /**
     * 권한 정보를 담는 클래스
     */
    public static class PermissionContext {
        private final Member member;
        private final MemberType memberType;
        private final List<Long> accessibleSellerIds;
        private final Long parentId;  // 자식인 경우 부모 ID

        public PermissionContext(Member member, MemberType memberType,
                                 List<Long> accessibleSellerIds, Long parentId) {
            this.member = member;
            this.memberType = memberType;
            this.accessibleSellerIds = accessibleSellerIds;
            this.parentId = parentId;
        }

        public Member getMember() { return member; }
        public MemberType getMemberType() { return memberType; }
        public List<Long> getAccessibleSellerIds() { return accessibleSellerIds; }
        public Long getParentId() { return parentId; }
        public boolean isParent() { return memberType == MemberType.PARENT; }
        public boolean isChild() { return memberType == MemberType.CHILD; }
        public Long getMemberId() { return member.getId(); }
    }

    /**
     * 회원 ID로 권한 컨텍스트 생성
     */
    public PermissionContext getPermissionContext(Long memberId) {
        Member member = memberRepository.findById(memberId)
                .orElseThrow(() -> new EntityNotFoundException("회원을 찾을 수 없습니다."));

        return createPermissionContext(member);
    }

    /**
     * 회원 객체로 권한 컨텍스트 생성
     */
    public PermissionContext createPermissionContext(Member member) {
        List<Long> accessibleSellerIds = new ArrayList<>();
        MemberType memberType;
        Long parentId = null;

        if (member.getParentsEmail() == null) {
            // 부모 계정: 본인 + 모든 자식 계정에 접근 가능
            memberType = MemberType.PARENT;
            accessibleSellerIds.add(member.getId());

            // 자식 계정들 추가
            List<Member> children = memberRepository.findByParentsEmail(member.getEmail());
            for (Member child : children) {
                accessibleSellerIds.add(child.getId());
            }

            log.debug("부모 계정 {} - 접근 가능한 판매자: {}", member.getId(), accessibleSellerIds);

        } else {
            // 자식 계정: 본인만 접근 가능
            memberType = MemberType.CHILD;
            accessibleSellerIds.add(member.getId());

            // 부모 ID 찾기 - 람다 변수 수정 문제 해결
            Optional<Member> parentOpt = memberRepository.findByEmail(member.getParentsEmail());
            if (parentOpt.isPresent()) {
                parentId = parentOpt.get().getId();
            }

            log.debug("자식 계정 {} - 부모: {}, 접근 가능한 판매자: {}",
                    member.getId(), parentId, accessibleSellerIds);
        }

        return new PermissionContext(member, memberType, accessibleSellerIds, parentId);
    }

    /**
     * 특정 판매자 ID에 접근 권한이 있는지 확인
     */
    public boolean hasAccessToSeller(Long memberId, Long sellerIdToAccess) {
        PermissionContext context = getPermissionContext(memberId);
        return context.getAccessibleSellerIds().contains(sellerIdToAccess);
    }



    /**
     * 회원이 부모 계정인지 확인
     */
    public boolean isParentAccount(Long memberId) {
        return getPermissionContext(memberId).isParent();
    }

    /**
     * 회원이 자식 계정인지 확인
     */
    public boolean isChildAccount(Long memberId) {
        return getPermissionContext(memberId).isChild();
    }

    /**
     * 부모 ID 조회 (자식인 경우)
     */
    public Long getParentId(Long childMemberId) {
        PermissionContext context = getPermissionContext(childMemberId);
        if (context.isChild()) {
            return context.getParentId();
        }
        return childMemberId; // 부모인 경우 본인 ID 반환
    }

    /**
     * 접근 가능한 모든 판매자 ID 목록 반환
     */
    public List<Long> getAccessibleSellerIds(Long memberId) {
        return getPermissionContext(memberId).getAccessibleSellerIds();
    }

    /**
     * 권한 정보 로깅 (디버그용)
     */
    public void logPermissionInfo(Long memberId) {
        PermissionContext context = getPermissionContext(memberId);
        log.info("회원 {} 권한 정보: 타입={}, 접근가능 판매자={}, 부모ID={}",
                memberId, context.getMemberType(), context.getAccessibleSellerIds(), context.getParentId());
    }
}