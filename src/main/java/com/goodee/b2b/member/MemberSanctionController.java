package com.goodee.b2b.member;

import com.goodee.b2b.security.CustomUserDetails;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 회원 제재 관련 API.
 *
 * - 제재 부여 (기존): 채팅 화면에서 관리자가 사용
 * - 제재 해제 (신규): 회원 관리 페이지에서 관리자가 사용
 * - 제재 이력 조회: 이력 모달에서 사용
 */
@RestController
@Slf4j
@RequiredArgsConstructor
@RequestMapping("/admin/member/sanction")
public class MemberSanctionController {

    private final MemberSanctionService sanctionService;
    private final MemberManagementService managementService;
    private final MemberRepository memberRepository;

    // ════════════════════════════════════════════════════════════════
    // 제재 이력 조회 (이력 모달용)
    // ════════════════════════════════════════════════════════════════

    /**
     * 특정 회원의 제재 이력 목록 (최신순).
     * AJAX GET — 회원 상세 모달에서 사용.
     */
    @GetMapping("/history/{memberId}")
    public ResponseEntity<List<SanctionHistoryDto>> history(@PathVariable Long memberId) {
        return ResponseEntity.ok(managementService.getSanctionHistory(memberId));
    }

    // ════════════════════════════════════════════════════════════════
    // 제재 해제 (신규)
    // ════════════════════════════════════════════════════════════════

    /**
     * 제재 해제 (관리자 수동).
     */
    @PostMapping("/release/{historyId}")
    public ResponseEntity<Map<String, Object>> release(
            @PathVariable Long historyId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {

        if (userDetails == null) {
            return ResponseEntity.status(401).body(Map.of(
                    "success", false,
                    "message", "로그인이 필요합니다."
            ));
        }

        Member admin = memberRepository.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new EntityNotFoundException("관리자 정보를 찾을 수 없습니다."));

        return sanctionService.releaseSanction(historyId, admin);
    }
}