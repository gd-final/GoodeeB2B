package com.goodee.b2b.product.service;

import com.goodee.b2b.category.CategoryRepository;
import com.goodee.b2b.product.ProductMapper;
import com.goodee.b2b.product.ProductStatus;
import com.goodee.b2b.product.dto.GroupedHistoryDto;
import com.goodee.b2b.product.dto.OptionGroupDto;
import com.goodee.b2b.product.dto.ProductForm;
import com.goodee.b2b.product.dto.QuantityPriceTierDto;
import com.goodee.b2b.product.entity.Product;
import com.goodee.b2b.product.entity.ProductHistory;
import com.goodee.b2b.product.repository.OptionGroupRepository;
import com.goodee.b2b.product.repository.ProductHistoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ProductHistoryService {

    private final ProductHistoryRepository productHistoryRepository;
    private final ProductMapper productMapper;
    private final CategoryRepository categoryRepository;
    private final OptionGroupRepository optionGroupRepository;

    /* ════════════════════════════════════════
       이력 조회
       ════════════════════════════════════════ */
    @Transactional(readOnly = true)
    public List<GroupedHistoryDto> getHistories(Product product) {
        List<ProductHistory> histories =
                productHistoryRepository.findByProductOrderByCreatedDesc(product);

        Map<String, List<ProductHistory>> grouped = new LinkedHashMap<>();
        histories.forEach(h -> {
            String key = h.getCreated().truncatedTo(ChronoUnit.SECONDS) + "_" + h.getChangedBy();
            grouped.computeIfAbsent(key, k -> new ArrayList<>()).add(h);
        });

        return grouped.values().stream()
                .map(GroupedHistoryDto::from)
                .collect(Collectors.toList());
    }

    /* ════════════════════════════════════════
       이력 저장 (공통)
       ════════════════════════════════════════ */
    @Transactional
    public void save(Product product, String targetColumn,
                     String valueBefore, String valueAfter,
                     String changedBy, String reason) {
        productHistoryRepository.save(ProductHistory.builder()
                .product(product)
                .targetColumn(targetColumn)
                .valueBefore(valueBefore)
                .valueAfter(valueAfter)
                .changedBy(changedBy)
                .reason(reason)
                .build());
    }

    /* ════════════════════════════════════════
       변경된 필드만 저장
       ════════════════════════════════════════ */
    @Transactional
    public void saveChanges(Product before, ProductForm after, String changedBy) {

        // 상품명
        String beforeDisplay = before.getDisplayName() != null ? before.getDisplayName() : "";
        String afterDisplay = after.getDisplayName() != null ? after.getDisplayName() : "";
        if (!beforeDisplay.equals(afterDisplay)) {
            save(before, "상품명", beforeDisplay, afterDisplay, changedBy, null);
        }

        // 판매가
        if (!before.getPrice().equals(after.getPrice())) {
            save(before, "판매가",
                    String.format("%,d", before.getPrice()) + "원",
                    String.format("%,d", after.getPrice()) + "원",
                    changedBy, null);
        }

        // 카테고리
        if (before.getCategory() != null && !before.getCategory().getId().equals(after.getCategoryId())) {
            String afterCategoryName = categoryRepository.findById(after.getCategoryId())
                    .map(c -> c.getCategoryName())
                    .orElse(String.valueOf(after.getCategoryId()));
            save(before, "카테고리",
                    before.getCategory().getCategoryName(),
                    afterCategoryName,
                    changedBy, null);
        }

        // 최소 주문 수량
        if (after.getMoq() != null && !before.getMoq().equals(after.getMoq())) {
            save(before, "최소 주문 수량",
                    before.getMoq() + "개",
                    after.getMoq() + "개",
                    changedBy, null);
        }

        // 제조지
        if (after.getNation() != null && !before.getNation().equals(after.getNation())) {
            save(before, "제조지",
                    nationToKorean(before.getNation()),
                    nationToKorean(after.getNation()),
                    changedBy, null);
        }

        // 태그
        String beforeTag = before.getTag() != null ? before.getTag() : "";
        String afterTag  = after.getTag()  != null ? after.getTag()  : "";
        if (!beforeTag.equals(afterTag)) {
            save(before, "태그", beforeTag, afterTag, changedBy, null);
        }

        // 옵션 사용 여부
        Boolean beforeIsOption = before.getIsOption() != null ? before.getIsOption() : false;
        Boolean afterIsOption  = after.getIsOption()  != null ? after.getIsOption()  : false;
        if (!beforeIsOption.equals(afterIsOption)) {
            save(before, "옵션 사용",
                    beforeIsOption ? "사용" : "미사용",
                    afterIsOption  ? "사용" : "미사용",
                    changedBy, null);
        }

        // 옵션 구성 변경 (옵션 사용 중인 경우)
        if (Boolean.TRUE.equals(afterIsOption) && after.getOptionGroups() != null) {
            String beforeOption = optionGroupsToKorean(
                    productMapper.toOptionGroupDtos(
                            optionGroupRepository.findByProductIdWithValues(before.getId())
                    )
            );
            String afterOption = optionGroupsToKorean(after.getOptionGroups());
            if (!beforeOption.equals(afterOption)) {
                save(before, "옵션 구성", beforeOption, afterOption, changedBy, null);
            }
        }

        // 수량별 단가
        String beforeTierJson = productMapper.serializeTiers(
                productMapper.parseTiers(before.getQuantityPriceTier()));
        String afterTierJson  = productMapper.serializeTiers(after.getQuantityPriceTiers());
        if (!beforeTierJson.equals(afterTierJson)) {
            save(before, "수량별 단가",
                    tierToKorean(productMapper.parseTiers(before.getQuantityPriceTier())),
                    tierToKorean(after.getQuantityPriceTiers()),
                    changedBy, null);
        }

        // 상품 광고
        Boolean beforeIsAd = before.getIsAd() != null ? before.getIsAd() : false;
        Boolean afterIsAd  = after.getIsAd()  != null ? after.getIsAd()  : false;
        if (!beforeIsAd.equals(afterIsAd)) {
            save(before, "상품 광고",
                    beforeIsAd ? "신청" : "미신청",
                    afterIsAd  ? "신청" : "미신청",
                    changedBy, null);
        }

        // 노출 등급
        int beforeLevel = before.getLevel() != null ? before.getLevel() : 0;
        int afterLevel  = after.getLevel()  != null ? after.getLevel()  : 0;
        if (beforeLevel != afterLevel) {
            save(before, "노출 등급",
                    levelToKorean(beforeLevel),
                    levelToKorean(afterLevel),
                    changedBy, null);
        }
    }

    /* ════════════════════════════════════════
       상태 변경 이력 저장
       ════════════════════════════════════════ */
    @Transactional
    public void saveStatusChange(Product product,
                                 ProductStatus before, ProductStatus after,
                                 String changedBy, String reason) {
        save(product, "상태",
                before != null ? statusToKorean(before) : null,
                statusToKorean(after),
                changedBy, reason);
    }

    /* ════════════════════════════════════════
       최초 등록 시 광고 이력 저장
       ════════════════════════════════════════ */
    @Transactional
    public void saveAdOnCreate(Product product, String changedBy) {
        boolean isAd  = Boolean.TRUE.equals(product.getIsAd());
        int level     = product.getLevel() != null ? product.getLevel() : 0;

        if (isAd) {
            save(product, "상품 광고", null, "신청", changedBy, null);
        }
        if (level > 0) {
            save(product, "노출 등급", null, levelToKorean(level), changedBy, null);
        }
    }

    /* ════════════════════════════════════════
       유틸
       ════════════════════════════════════════ */
    private String statusToKorean(ProductStatus status) {
        return switch (status) {
            case PENDING         -> "승인 대기";
            case SALE            -> "판매중";
            case SUSPENDED       -> "판매 중지";
            case FORCE_SUSPENDED -> "강제 중지";
            case REJECTED        -> "반려";
            case DELETED         -> "삭제됨";
        };
    }

    private String nationToKorean(String nation) {
        return switch (nation) {
            case "KR" -> "한국";
            case "CN" -> "중국";
            default   -> nation;
        };
    }

    private String levelToKorean(int level) {
        return switch (level) {
            case 1  -> "추천 (70,000원)";
            case 2  -> "프리미엄 (150,000원)";
            default -> "일반 (0원)";
        };
    }

    private String tierToKorean(List<QuantityPriceTierDto> tiers) {
        if (tiers == null || tiers.isEmpty()) return "-";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < tiers.size(); i++) {
            QuantityPriceTierDto t = tiers.get(i);
            sb.append(i + 1).append("구간: ");
            sb.append(t.getMinQty()).append("개");
            if (t.getMaxQty() != null) {
                sb.append(" ~ ").append(t.getMaxQty()).append("개");
            } else {
                sb.append(" 이상");
            }
            sb.append(" / ").append(String.format("%,d", t.getUnitPrice())).append("원");
            if (i < tiers.size() - 1) sb.append("\n");
        }
        return sb.toString();
    }

    private String optionGroupsToKorean(List<OptionGroupDto> groups) {
        if (groups == null || groups.isEmpty()) return "없음";
        return groups.stream()
                .map(g -> {
                    String values = g.getValues().stream()
                            .map(v -> v.getValue() +
                                    (v.getAddPrice() != null && v.getAddPrice() > 0
                                            ? "(+" + String.format("%,d", v.getAddPrice()) + "원)"
                                            : ""))
                            .collect(Collectors.joining(", "));
                    return g.getGroupName() + ": " + values;
                })
                .collect(Collectors.joining(" / "));
    }
}