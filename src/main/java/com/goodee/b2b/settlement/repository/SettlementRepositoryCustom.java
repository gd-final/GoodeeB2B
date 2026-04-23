package com.goodee.b2b.settlement.repository;

import com.goodee.b2b.settlement.dto.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public interface SettlementRepositoryCustom {

    // 판매자 (자식 계정용)
    Page<SettlementListDto> searchSettlements(SettlementSearchDto searchDto, List<Long> sellerIds, Pageable pageable);
    SettlementDetailDto findSettlementDetail(Long settlementId);
    Map<String, Long> countByStatus(List<Long> sellerIds);
    Page<SettlementItemDto> searchSettlementItems(Long settlementId,
                                                  String productName,
                                                  LocalDateTime confirmedFrom,
                                                  LocalDateTime confirmedTo,
                                                  Boolean refunded,
                                                  Pageable pageable);

}