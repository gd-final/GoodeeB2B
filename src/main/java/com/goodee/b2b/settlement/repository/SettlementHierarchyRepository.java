package com.goodee.b2b.settlement.repository;

import com.goodee.b2b.settlement.dto.AdminSettlementDetailDto;
import com.goodee.b2b.settlement.dto.AdminSettlementListDto;
import com.goodee.b2b.settlement.dto.SettlementItemDto;
import com.goodee.b2b.settlement.dto.SettlementSearchDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * 부모-자식 계층 구조 관련 정산 쿼리를 담당하는 Repository
 * - 복잡한 부모-자식 집계 로직 분리
 * - 기존 SettlementRepositoryCustomImpl의 부담 덜어주기
 */
public interface SettlementHierarchyRepository {


    // 부모 계정용 정산 목록 조회 (자신 + 모든 자식 데이터 집계)
    Page<AdminSettlementListDto> findSettlementsForParent(SettlementSearchDto searchDto,
                                                          Long parentSellerId,
                                                          Pageable pageable);

    // 관리자용 정산 목록 조회 (모든 부모별로 집계)
    Page<AdminSettlementListDto> findSettlementsForAdmin(SettlementSearchDto searchDto,
                                                         Pageable pageable);

    // 부모-자식 구조의 상세 정산 내역
    AdminSettlementDetailDto findSettlementDetailForParent(Long parentSellerId,
                                                           String yearMonth);

    // 부모별 상태 카운트
    Map<String, Long> countByStatusForParent(Long parentSellerId);

    // 관리자용 상태 카운트 (모든 부모별로 집계)
    Map<String, Long> countByStatusForAdmin();

    // 부모+자식 통합 정산 항목 조회 (DB 레벨 최적화)
    Page<SettlementItemDto> findSettlementItemsForParent(Long parentSellerId,
                                                         String yearMonth,
                                                         Long sellerId,
                                                         String productName,
                                                         LocalDateTime confirmedFrom,
                                                         LocalDateTime confirmedTo,
                                                         Boolean refunded,
                                                         Pageable pageable);
}