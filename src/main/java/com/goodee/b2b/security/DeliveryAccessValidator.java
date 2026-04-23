package com.goodee.b2b.security;

import com.goodee.b2b.member.Member;
import com.goodee.b2b.member.MemberRepository;
import com.goodee.b2b.orderment.Orderment;
import com.goodee.b2b.orderment.OrdermentRepository;
import com.goodee.b2b.utils.exception.exs.AccessDeniedException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

// DeliveryAccessValidator.java (컴포넌트)
@Component
@RequiredArgsConstructor
public class DeliveryAccessValidator {

    private final OrdermentRepository ordermentRepository;
    private final MemberRepository memberRepository;

    public void validateBuyerAccess(CustomUserDetails user, Long ordermentId) {
        Orderment orderment = ordermentRepository.findById(ordermentId)
                .orElseThrow(() -> new IllegalArgumentException("주문 정보를 찾을 수 없습니다."));
        List<Long> allIds = getAllIds(user);
        if (!allIds.contains(orderment.getBuyerId())) {
            throw new AccessDeniedException("접근 권한이 없습니다.");
        }
    }

    public void validateSellerAccess(CustomUserDetails user, Long ordermentId) {
        Orderment orderment = ordermentRepository.findById(ordermentId)
                .orElseThrow(() -> new IllegalArgumentException("주문 정보를 찾을 수 없습니다."));
        List<Long> allIds = getAllIds(user);
        if (!allIds.contains(orderment.getSellerId())) {
            throw new AccessDeniedException("접근 권한이 없습니다.");
        }
    }

    private List<Long> getAllIds(CustomUserDetails user) {
        if (user.isParent()) {
            List<Member> children = memberRepository.findByParentsEmail(user.getUsername());
            List<Long> ids = new ArrayList<>(children.stream().map(Member::getId).toList());
            ids.add(user.getMemberId());
            return ids;
        }
        return List.of(user.getMemberId());
    }
}