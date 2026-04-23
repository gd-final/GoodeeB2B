package com.goodee.b2b.product.service;

import com.goodee.b2b.utils.exception.exs.ProductException;
import com.goodee.b2b.category.Category;
import com.goodee.b2b.category.CategoryRepository;
import com.goodee.b2b.product.dto.*;
import com.goodee.b2b.product.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class ProductValidationService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("[a-zA-Z0-9._%+\\-]+@[a-zA-Z0-9.\\-]+\\.[a-zA-Z]{2,}");

    private static final Pattern PHONE_PATTERN =
            Pattern.compile("(\\d{2,3}[\\-.]\\d{3,4}[\\-.]\\d{4}|\\d{9,11})");

    private static final int CATEGORY_CODE_LENGTH_LARGE  = 2;
    private static final int CATEGORY_CODE_LENGTH_MIDDLE = 4;
    private static final int CATEGORY_CODE_LENGTH_SMALL  = 6;

    private static final int MAX_OPTION_GROUPS      = 3;  // 최대 그룹 수
    private static final int MAX_OPTION_VALUES      = 3;  // 그룹당 최대 값 수
    private static final int MAX_PRICE_TIERS        = 6;  // 수량별 단가 최대 구간 수

    public void validate(ProductForm form, Long productId) {
        validateProductName(form.getName(), productId);
        validateCategory(form.getCategoryId());
        validateQuantityPriceTiers(form.getQuantityPriceTiers());
        validateMoq(form.getMoq(), form.getQuantityPriceTiers());

        if (Boolean.TRUE.equals(form.getIsOption())) {
            validateOptionGroups(form.getOptionGroups());

        }
    }

    // 상품명 검증
    private void validateProductName(String name, Long excludeProductId) {
        if (name == null || name.isBlank()) {
            throw new ProductException("상품명을 입력해 주세요.");
        }

        String normalizedName = name.trim();

        if (EMAIL_PATTERN.matcher(normalizedName).find()) {
            throw new ProductException("상품명에 이메일 주소를 포함할 수 없습니다.");
        }

        if (PHONE_PATTERN.matcher(normalizedName).find()) {
            throw new ProductException("상품명에 연락처를 포함할 수 없습니다.");
        }

        boolean isDuplicate = (excludeProductId == null)
                ? productRepository.existsByNameAndIsDeletedFalse(normalizedName)
                : productRepository.existsByNameAndIsDeletedFalseAndIdNot(normalizedName, excludeProductId);

        if (isDuplicate) {
            throw new ProductException("이미 등록된 상품명입니다: " + normalizedName);
        }
    }

    // 카테고리 검증
    // 카테고리 검증
    private void validateCategory(Long categoryId) {
        if (categoryId == null) {
            throw new ProductException("카테고리를 선택해 주세요.");
        }

        Category category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new ProductException("존재하지 않는 카테고리입니다."));

        if (!Boolean.TRUE.equals(category.getIsUse())) {
            throw new ProductException("사용할 수 없는 카테고리입니다.");
        }

        String categoryCode = category.getCategoryCode();
        if (categoryCode == null || categoryCode.isBlank()) {
            throw new ProductException("카테고리 코드가 올바르지 않습니다.");
        }

        int codeLength = categoryCode.trim().length();

        // 대분류는 선택 불가 (중분류/소분류만 허용)
        if (codeLength == CATEGORY_CODE_LENGTH_LARGE) {
            throw new ProductException("대분류는 직접 선택할 수 없습니다.");
        }

        // 중분류 또는 소분류만 통과
        if (codeLength != CATEGORY_CODE_LENGTH_MIDDLE && codeLength != CATEGORY_CODE_LENGTH_SMALL) {
            throw new ProductException("올바른 카테고리를 선택해 주세요.");
        }
    }

    // 수량별 단가 구간 검증
    private void validateQuantityPriceTiers(List<QuantityPriceTierDto> tiers) {
        if (tiers == null || tiers.isEmpty()) {
            throw new ProductException("수량별 단가 구간을 1개 이상 입력해 주세요.");
        }

        // 최대 구간 수 제한
        if (tiers.size() > MAX_PRICE_TIERS) {
            throw new ProductException(
                    "수량별 단가 구간은 최대 " + MAX_PRICE_TIERS + "개까지 등록할 수 있습니다."
            );
        }

        for (int i = 0; i < tiers.size(); i++) {
            QuantityPriceTierDto tier = tiers.get(i);
            int no = i + 1;

            if (tier.getTier() == null || tier.getTier() != no) {
                throw new ProductException(
                        no + "번 구간의 구간 번호가 올바르지 않습니다. (기대값: " + no + ")"
                );
            }

            if (tier.getMinQty() == null || tier.getMinQty() < 1) {
                throw new ProductException(no + "번 구간의 최소 수량은 1 이상이어야 합니다.");
            }

            if (tier.getMaxQty() != null && tier.getMaxQty() <= tier.getMinQty()) {
                throw new ProductException(no + "번 구간의 최대 수량은 최소 수량보다 커야 합니다.");
            }

            if (tier.getUnitPrice() == null || tier.getUnitPrice() < 1) {
                throw new ProductException(no + "번 구간의 단가는 1 이상이어야 합니다.");
            }

            if (i > 0) {
                QuantityPriceTierDto prev = tiers.get(i - 1);

                if (prev.getMaxQty() != null && tier.getMinQty() != prev.getMaxQty() + 1) {
                    throw new ProductException(
                            no + "번 구간의 최소 수량은 이전 구간 최대 수량 + 1이어야 합니다."
                    );
                }

                if (tier.getUnitPrice() >= prev.getUnitPrice()) {
                    throw new ProductException(
                            no + "번 구간의 단가는 이전 구간(" + prev.getUnitPrice() + "원)보다 낮아야 합니다."
                    );
                }
            }
        }
    }

    // MOQ 검증
    private void validateMoq(Integer moq, List<QuantityPriceTierDto> tiers) {
        if (moq == null || moq < 1) {
            throw new ProductException("최소 주문 수량은 1 이상이어야 합니다.");
        }

        if (tiers != null && !tiers.isEmpty()) {
            Integer firstMinQty = tiers.get(0).getMinQty();
            if (firstMinQty != null && !moq.equals(firstMinQty)) {
                throw new ProductException(
                        "최소 주문 수량(" + moq + ")은 수량별 단가 첫 번째 구간의 최소 수량(" + firstMinQty + ")과 같아야 합니다."
                );
            }
        }
    }

    // 옵션 그룹+값 검증
    private void validateOptionGroups(List<OptionGroupDto> groups) {
        if (groups == null || groups.isEmpty()) {
            throw new ProductException("옵션 사용 시 옵션 그룹을 1개 이상 입력해 주세요.");
        }

        // 그룹 수 제한
        if (groups.size() > MAX_OPTION_GROUPS) {
            throw new ProductException(
                    "옵션 그룹은 최대 " + MAX_OPTION_GROUPS + "개까지 등록할 수 있습니다."
            );
        }

        Set<String> groupNames = new HashSet<>();

        for (int i = 0; i < groups.size(); i++) {
            OptionGroupDto group = groups.get(i);
            int no = i + 1;

            if (group.getGroupName() == null || group.getGroupName().isBlank()) {
                throw new ProductException(no + "번 옵션 그룹명을 입력해 주세요.");
            }

            String groupName = group.getGroupName().trim();

            // 그룹명 중복 검증
            if (!groupNames.add(groupName)) {
                throw new ProductException("중복된 옵션 그룹명이 있습니다: " + groupName);
            }

            if (group.getValues() == null || group.getValues().isEmpty()) {
                throw new ProductException(
                        "'" + groupName + "' 그룹에 옵션 값을 1개 이상 입력해 주세요."
                );
            }

            // 그룹당 값 수 제한
            if (group.getValues().size() > MAX_OPTION_VALUES) {
                throw new ProductException(
                        "'" + groupName + "' 그룹의 옵션 값은 최대 " + MAX_OPTION_VALUES + "개까지 등록할 수 있습니다."
                );
            }

            Set<String> valueNames = new HashSet<>();
            for (int j = 0; j < group.getValues().size(); j++) {
                OptionValueDto value = group.getValues().get(j);
                int vNo = j + 1;

                if (value.getValue() == null || value.getValue().isBlank()) {
                    throw new ProductException(
                            "'" + groupName + "' 그룹의 " + vNo + "번 옵션 값을 입력해 주세요."
                    );
                }

                String valueName = value.getValue().trim();

                // 값 중복 검증
                if (!valueNames.add(valueName)) {
                    throw new ProductException(
                            "'" + groupName + "' 그룹에 중복된 옵션 값이 있습니다: " + valueName
                    );
                }
            }
        }
    }

    // 옵션 조합 검증
    private void validateOptionCombinations(List<ProductOptionDto> options,
                                            List<OptionGroupDto> groups) {
        if (options == null || options.isEmpty()) {
            throw new ProductException("옵션 사용 시 옵션 조합을 1개 이상 입력해 주세요.");
        }

        int groupCount = groups.size();
        Set<String> seen = new HashSet<>();

        for (int i = 0; i < options.size(); i++) {
            ProductOptionDto opt = options.get(i);
            int no = i + 1;

            if (opt.getOptionValueIds() == null || opt.getOptionValueIds().isEmpty()) {
                throw new ProductException(no + "번 조합의 옵션 값이 없습니다.");
            }

            // 조합의 옵션 수 = 그룹 수 일치 여부
            if (opt.getOptionValueIds().size() != groupCount) {
                throw new ProductException(
                        no + "번 조합의 옵션 수(" + opt.getOptionValueIds().size() +
                                ")가 그룹 수(" + groupCount + ")와 일치하지 않습니다."
                );
            }

            if (opt.getAddPrice() != null && opt.getAddPrice() < 0) {
                throw new ProductException(no + "번 조합의 추가금은 0 이상이어야 합니다.");
            }

            // 조합 중복 검증
            String key = opt.getOptionValueIds().toString();
            if (!seen.add(key)) {
                throw new ProductException(no + "번 조합이 중복됩니다: " + key);
            }
        }
    }
}