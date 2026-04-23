package com.goodee.b2b.member;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

public interface MemberRepositoryForDsl {
    List<MemberResponseDto> getChildWithRole(String parentsEmail);

    Page<MemberApprovalListDto> searchApprovalMembers(
            MemberApprovalSearchDto searchDto,
            Pageable pageable);

    Optional<MemberApprovalDetailDto> findApprovalDetailById(Long memberId);

    Page<Member> searchMembers(MemberSearchDto searchDto, Pageable pageable);


}
