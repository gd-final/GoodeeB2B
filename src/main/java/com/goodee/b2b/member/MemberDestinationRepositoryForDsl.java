package com.goodee.b2b.member;


import java.util.List;

public interface MemberDestinationRepositoryForDsl {
    List<MemberDestinationResponseDto> getMyDestination(List<Long> memberIds, Long calledId);
}
