package com.goodee.b2b.product;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.goodee.b2b.file.FileResponseDto;
import com.goodee.b2b.file.FileService;
import com.goodee.b2b.file.FileUpload;
import com.goodee.b2b.product.dto.*;
import com.goodee.b2b.product.entity.OptionGroup;
import com.goodee.b2b.product.entity.OptionValue;
import com.goodee.b2b.product.entity.Product;
import com.goodee.b2b.product.entity.ProductOption;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Component
@RequiredArgsConstructor
public class ProductMapper {

    private final ObjectMapper objectMapper;
    private final FileService fileService;

    // 단건 조회용 (파일 목록 직접 전달)
    public ProductDto toDto(Product product,
                            List<QuantityPriceTierDto> tiers,
                            List<OptionGroupDto> optionGroups,
                            List<ProductOptionDto> options,
                            List<GroupedHistoryDto> histories,
                            List<FileUpload> files) {

        Map<String, List<FileResponseDto>> filesByRole = groupFilesByRole(files);

        return buildDto(product, tiers, optionGroups, options, histories,
                filesByRole.getOrDefault("main", List.of()),
                filesByRole.getOrDefault("detail", List.of()),
                filesByRole.getOrDefault("file", List.of()));
    }

    // FileUpload 리스트 → fileRole 기준으로 그룹핑 후 FileResponseDto 변환
    private Map<String, List<FileResponseDto>> groupFilesByRole(List<FileUpload> files) {
        if (files == null || files.isEmpty()) return Map.of();
        return files.stream()
                .collect(Collectors.groupingBy(
                        f -> f.getFileRole() != null ? f.getFileRole() : "unknown",
                        Collectors.mapping(fileService::mapToFileResponseDto, Collectors.toList())
                ));
    }

    private ProductDto buildDto(Product product,
                                List<QuantityPriceTierDto> tiers,
                                List<OptionGroupDto> optionGroups,
                                List<ProductOptionDto> options,
                                List<GroupedHistoryDto> histories,
                                List<FileResponseDto> mainImgs,
                                List<FileResponseDto> detailImgs,
                                List<FileResponseDto> productFiles) {
        return ProductDto.builder()
                .id(product.getId())
                .name(product.getName())
                .displayName(product.getDisplayName())
                .price(product.getPrice())
                .mainImgs(mainImgs)
                .detailImgs(detailImgs)
                .productFiles(productFiles)
                .tag(product.getTag())
                .moq(product.getMoq())
                .nation(product.getNation())
                .isOption(product.getIsOption())
                .isAd(product.getIsAd())
                .level(product.getLevel())
                .salesCount(product.getSalesCount())
                .viewCount(product.getViewCount())
                .productStatus(product.getProductStatus())
                .rejectReason(product.getRejectReason())
                .categoryId(product.getCategory() != null ? product.getCategory().getId() : null)
                .categoryName(product.getCategory() != null ? product.getCategory().getCategoryName() : null)
                .categoryCode(product.getCategory() != null ? product.getCategory().getCategoryCode() : null)
                .sellerName(product.getMember() != null ? product.getMember().getName() : null)
                .quantityPriceTiers(tiers)
                .optionGroups(optionGroups)
                .options(options)
                .histories(histories)
                .created(product.getCreated())
                .updated(product.getUpdated())
                .build();
    }

    // OptionGroup 엔티티 → DTO 변환
    public List<OptionGroupDto> toOptionGroupDtos(List<OptionGroup> groups) {
        if (groups == null) return List.of();
        return groups.stream()
                .map(g -> OptionGroupDto.builder()
                        .id(g.getId())
                        .groupName(g.getGroupName())
                        .isAvailable(g.getIsAvailable())
                        .sortNo(g.getSortNo())
                        .values(toOptionValueDtos(g.getValues()))
                        .build())
                .toList();
    }

    // OptionValue 엔티티 → DTO 변환 (addPrice 포함)
    public List<OptionValueDto> toOptionValueDtos(List<OptionValue> values) {
        if (values == null) return List.of();
        return values.stream()
                .map(v -> OptionValueDto.builder()
                        .id(v.getId())
                        .value(v.getValue())
                        .addPrice(v.getAddPrice()) // 추가
                        .isAvailable(v.getIsAvailable())
                        .sortNo(v.getSortNo())
                        .build())
                .toList();
    }

    // ProductOption 엔티티 → DTO 변환
    public List<ProductOptionDto> toOptionDtos(List<ProductOption> options) {
        if (options == null) return List.of();
        return options.stream()
                .map(o -> ProductOptionDto.builder()
                        .id(o.getId())
                        .optionValueIds(o.getOptionValueIds())
                        .addPrice(o.getAddPrice())
                        .isAvailable(o.getIsAvailable())
                        .build())
                .toList();
    }

    public String serializeTiers(List<QuantityPriceTierDto> tiers) {
        try {
            return objectMapper.writeValueAsString(tiers != null ? tiers : List.of());
        } catch (JsonProcessingException e) {
            throw new RuntimeException("수량별 단가 직렬화 실패", e);
        }
    }

    public List<QuantityPriceTierDto> parseTiers(String json) {
        if (json == null || json.isBlank()) return List.of();
        try {
            while (json.startsWith("\"")) {
                json = objectMapper.readValue(json, String.class);
            }
            return objectMapper.readValue(json, new TypeReference<List<QuantityPriceTierDto>>() {});
        } catch (JsonProcessingException e) {
            log.warn("수량별 단가 역직렬화 실패. 원본 json = {}, 원인 = {}", json, e.getMessage());
            return List.of();
        }
    }
}