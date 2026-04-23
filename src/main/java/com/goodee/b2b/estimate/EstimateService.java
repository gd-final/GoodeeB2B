package com.goodee.b2b.estimate;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.goodee.b2b.estimate.history.EstimateHistory;
import com.goodee.b2b.estimate.history.EstimateHistoryItem;
import com.goodee.b2b.estimate.history.EstimateHistoryItemRepository;
import com.goodee.b2b.estimate.history.EstimateHistoryRepository;
import com.goodee.b2b.member.BuyerGrade;
import com.goodee.b2b.member.Member;
import com.goodee.b2b.member.MemberRepository;
import com.goodee.b2b.orderment.OrderSelectionRequestDto;
import com.goodee.b2b.orderment.OrderStatus;
import com.goodee.b2b.orderment.Orderment;
import com.goodee.b2b.orderment.OrdermentRepository;
import com.goodee.b2b.product.dto.ProductManagementListDto;
import com.goodee.b2b.product.dto.ProductManagementSearchDto;
import com.goodee.b2b.product.entity.OptionValue;
import com.goodee.b2b.product.entity.Product;
import com.goodee.b2b.product.entity.ProductOption;
import com.goodee.b2b.product.repository.OptionValueRepository;
import com.goodee.b2b.product.repository.ProductOptionRepository;
import com.goodee.b2b.product.repository.ProductRepository;
import com.goodee.b2b.product.service.ProductService;
import com.goodee.b2b.utils.ApiResponseDto;
import com.goodee.b2b.utils.notification.NotificationResponseDto;
import com.goodee.b2b.utils.notification.NotificationService;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class EstimateService {

    private final EstimateRepository estimateRepository;
    private final EstimateItemRepository estimateItemRepository;
    private final ProductRepository productRepository;
    private final MemberRepository memberRepository;
    private final ProductOptionRepository productOptionRepository;
    private final ProductService productService;
    private final ObjectMapper objectMapper;
    private final OptionValueRepository optionValueRepository;
    private final EstimateHistoryRepository estimateHistoryRepository;
    private final EstimateHistoryItemRepository estimateHistoryItemRepository;
    private final OrdermentRepository ordermentRepository;
    private final NotificationService notificationService;



    // 견적서 생성
    @Transactional
    public ApiResponseDto createEstimate(EstimateDto estimateDto, String buyerEmail) {
        if (estimateDto == null) {
            return ApiResponseDto.builder().success(false).message("견적서 정보가 누락되었습니다.").build();
        }
        
        // 상품 자체가 null인데 id로만 null체크하면  -> null에서 id꺼낼려하니 npe 발생
        if (estimateDto.getProduct() == null || estimateDto.getProduct().getProductId() == null) {
            return ApiResponseDto.builder().success(false).message("상품 정보가 누락되었습니다.").build();
        }

        Product product = productRepository.findById(estimateDto.getProduct().getProductId())
                .orElseThrow(() -> new IllegalArgumentException("상품을 찾을 수 없습니다."));

        Member buyer = memberRepository.findByEmail(buyerEmail)
                .orElseThrow(() -> new IllegalArgumentException("구매자를 찾을 수 없습니다."));

        Member seller = product.getMember();
        // 같은 회사 상품 구매 막기
        String buyerRootEmail = buyer.getParentsEmail() != null
                ? buyer.getParentsEmail()
                : buyer.getEmail();

        String sellerRootEmail = seller.getParentsEmail() != null
                ? seller.getParentsEmail()
                : seller.getEmail();

        if (buyerRootEmail.equals(sellerRootEmail)) {
            return ApiResponseDto.builder()
                    .success(false)
                    .message("같은 소속 회사의 상품은 구매할 수 없습니다.")
                    .build();
        }

        // 보낸 이메일 구매자 계정 이메일 비교
        if (!buyer.getEmail().equals(estimateDto.getEmail())) {
            return ApiResponseDto.builder().success(false).message("담당자 이메일과 일치하지 않습니다.").build();
        }
        // 보낸 담당자명 구매자명과 비교
        if (!buyer.getManagerName().equals(estimateDto.getManagerName())) {
            return ApiResponseDto.builder().success(false).message("담당자명이 일치하지 않습니다.").build();
        }
        // 보낸 담당자 폰 구매자 폰과 비교
        String buyerPhone = onlyDigits(buyer.getManagerPhone());
        String requestPhone = onlyDigits(estimateDto.getPhone());
        if (buyerPhone == null || !buyerPhone.equals(requestPhone)) {
            return ApiResponseDto.builder().success(false).message("회원 전화번호와 일치하지 않습니다.").build();
        }

        boolean multiDeliveryEnable = Boolean.TRUE.equals(estimateDto.getMultiDelivery());


        validateEstimateItems(estimateDto);
        validateEstimateAmounts(estimateDto);

        // 단가
        Integer unitPrice = estimateDto.getProduct().getUnitPrice();
        Integer salePercent = buyer.getBuyerGrade().getBenefit();
        // 할인된 단가
        Integer saleUnitPrice = Math.round(unitPrice * (1 - salePercent / 100.0f));
        Integer salePrice = estimateDto.getProduct().getSalePrice();
        Integer totalPrice = calculateEstimateTotalPrice(estimateDto.getProduct());

        // 부가세
        Integer vat = Math.round(estimateDto.getProduct().getSupplyPrice() * (0.1f));

        Estimate estimate = Estimate.builder()
                .buyer(buyer)
                .seller(seller)
                .product(product)
                .productName(product.getName())
                .productDisplayName(resolveProductDisplayName(product))
                .nation(resolveProductNation(product))
                .productImg(estimateDto.getProductImg() != null ? estimateDto.getProductImg() : product.getMainImg())
                .unitPrice(estimateDto.getProduct().getUnitPrice())
                .supplyPrice(estimateDto.getProduct().getSupplyPrice())
                .vat(vat)
                .totalPrice(totalPrice)
                .finalTotalPrice(totalPrice)
                .salePercent(salePercent)
                .salePrice(salePrice)
                .saleUnitPrice(saleUnitPrice)
                .sellerSalePrice(0)
                .totalQuantity(estimateDto.getProduct().getTotalQuantity())
                .companyName(estimateDto.getCompanyName())
                .managerName(estimateDto.getManagerName())
                .email(estimateDto.getEmail())
                .phone(estimateDto.getPhone())
                .requestNote(estimateDto.getRequestNote())
                .description(estimateDto.getDescription())
                .sellerNote(null)
                .estimateStatus(EstimateStatus.REQUESTED)
                .scheduleAt(estimateDto.getScheduleAt().atStartOfDay())
                .build();


        Estimate savedEstimate = estimateRepository.save(estimate);


        List<EstimateItem> estimateItems;

        if (estimateDto.getProduct().getOptions() == null || estimateDto.getProduct().getOptions().isEmpty()) {
            estimateItems = List.of(
                    EstimateItem.builder()
                            .estimateId(savedEstimate.getEstimateId())
                            .productId(product.getId())
                            .productName(product.getName())
                            .productDisplayName(resolveProductDisplayName(product))
                            .quantity(estimateDto.getProduct().getTotalQuantity())
                            .productTotalPrice(saleUnitPrice * estimateDto.getProduct().getTotalQuantity())
                            .optionAddPrice(0)
                            .optionTotalPrice(0)
                            .snapshotOption("[]")
                            .snapshotOpValueIds("[]")
                            .multideliveryOptionEnabled(multiDeliveryEnable)
                            .build()
            );
        } else {
            estimateItems = estimateDto.getProduct().getOptions().stream()
                    .map(option -> {
                        ProductOption productOption = productOptionRepository.findById(option.getProductOptionId())
                                .orElseThrow(() -> new IllegalArgumentException("옵션 정보를 찾을 수 없습니다."));

                        return EstimateItem.builder()

                                .estimateId(savedEstimate.getEstimateId())
                                .productId(product.getId())
                                .productName(product.getName())
                                .productDisplayName(resolveProductDisplayName(product))
                                .quantity(option.getQuantity())
                                .productTotalPrice(saleUnitPrice * option.getQuantity())
                                .optionAddPrice(option.getOptionAddPrice() != null ? option.getOptionAddPrice() : 0)
                                .optionTotalPrice(option.getOptionTotalPrice() != null ? option.getOptionTotalPrice() : 0)
                                .snapshotOption(toJsonString(buildSnapshotOptions(productOption)))
                                .snapshotOpValueIds(toJsonString(productOption.getOptionValueIds()))
                                .multideliveryOptionEnabled(multiDeliveryEnable)
                                .build();
                    })
                    .toList();

        }


        estimateItemRepository.saveAll(estimateItems);
        // 히스토리
        saveEstimateHistory(savedEstimate, "REQUEST_CREATED", "BUYER", buyer.getId());

        return ApiResponseDto.builder()
                .success(true)
                .message("접수가 완료되었습니다.")
                .build();

    }


    // JSON 변환
    private String toJsonString(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception e) {
            throw new IllegalArgumentException("옵션 스냅샷 JSON 변환에 실패했습니다.", e);
        }
    }


    // 견적서 조회리스트(구매자)
//    ProductOption 안의 optionValueIds를 꺼낸다.
//            -> optionValueIds로 OptionValue들을 조회한다.
//            -> 각 OptionValue에서 옵션값 이름을 가져온다.
//            -> 각 OptionValue가 속한 OptionGroup에서 옵션 그룹명을 가져온다.
//            -> optionGroupName, optionValueName, addPrice 형태의 객체 배열을 만든다.
    private List<Map<String, Object>> buildSnapshotOptions(ProductOption productOption) {
        List<Long> optionValueIds = productOption.getOptionValueIds() != null
                ? productOption.getOptionValueIds()
                : List.of();

        Map<Long, OptionValue> optionValueMap = optionValueRepository.findAllById(optionValueIds).stream()
                .collect(Collectors.toMap(OptionValue::getId, Function.identity()));

        return optionValueIds.stream()
                .map(id -> {
                    OptionValue optionValue = optionValueMap.get(id);
                    Map<String, Object> snapshot = new LinkedHashMap<>();
                    snapshot.put("optionGroupName",
                            optionValue != null && optionValue.getOptionGroup() != null
                                    ? optionValue.getOptionGroup().getGroupName()
                                    : null);
                    snapshot.put("optionValueName", optionValue != null ? optionValue.getValue() : null);
                    snapshot.put("addPrice", optionValue != null ? optionValue.getAddPrice() : 0);
                    return snapshot;
                })
                .toList();
    }

    @Transactional
    public Page<EstimateDto> findMyEstimates(String buyerEmail, EstimateSearchDto searchDto, int page) {
        Pageable pageable = PageRequest.of(page, 10, Sort.by(Sort.Direction.DESC, "estimateId"));

        return estimateRepository.searchMyEstimates(buyerEmail, searchDto, pageable)
                .map(this::toEstimateDto);
    }


    // 견적 조회 상세(구매자)
    @Transactional
    public EstimateDto findMyEstimateDetail(Long estimateId, String buyerEmail) {
        Estimate estimate = estimateRepository.findById(estimateId)
                .orElseThrow(() -> new IllegalArgumentException("견적서를 찾을 수 없습니다."));

        if (!estimate.getBuyer().getEmail().equals(buyerEmail)) {
            throw new IllegalArgumentException("해당 견적서를 조회할 권한이 없습니다.");
        }

        List<EstimateItem> estimateItems = estimateItemRepository.findByEstimateId(estimateId);
        boolean multiDelivery = estimateItems.stream()
                .anyMatch(EstimateItem::isMultideliveryOptionEnabled);

        List<EstimateItemDto> itemDto = estimateItems.stream()
                .map(item -> EstimateItemDto.builder()
                        .id(item.getId())
                        .estimateId(item.getEstimateId())
                        .productId(item.getProductId())
                        .productName(resolveEstimateItemProductDisplayName(item))
                        .productDisplayName(resolveEstimateItemProductDisplayName(item))
                        .quantity(item.getQuantity())
                        .productTotalPrice(item.getProductTotalPrice())
                        .optionAddPrice(item.getOptionAddPrice())
                        .optionTotalPrice(item.getOptionTotalPrice())
                        .snapshotOption(item.getSnapshotOption())
                        .snapshotOpValueIds(item.getSnapshotOpValueIds())
                        .optionSummary(buildEstimateItemOptionSummary(item))

                        .build())
                .toList();

        return Todto(estimate)
                .items(itemDto)
                .multiDelivery(multiDelivery)
                .resubmit(false)
                .build();
    }

    // 견적서 조회 리스트(판매자)
    public Page<EstimateDto> findSellerEstimates(String sellerEmail, int page) {
        Pageable pageable = PageRequest.of(page, 10, Sort.by(Sort.Direction.DESC, "estimateId"));
        return estimateRepository.findBySeller_EmailOrderByCreatedAtDesc(sellerEmail, pageable)
                .map(this::toEstimateDto);
    }

    @Transactional(readOnly = true)
    public Page<EstimateDto> findSellerEstimates(String sellerEmail,
                                                 Long productId,
                                                 EstimateSearchDto searchDto,
                                                 int page) {
        Pageable pageable = PageRequest.of(page, 10, Sort.by(Sort.Direction.DESC, "estimateId"));
        return estimateRepository.searchSellerEstimates(sellerEmail, productId, searchDto, pageable)
                .map(this::toEstimateDto);
    }

    @Transactional(readOnly = true)
    public Page<ProductManagementListDto> findSellerEstimateProducts(Long sellerId, int page) {
        ProductManagementSearchDto searchDto = new ProductManagementSearchDto();
        return findSellerEstimateProducts(sellerId, searchDto, page);
    }

    @Transactional(readOnly = true)
    public Page<ProductManagementListDto> findSellerEstimateProducts(Long sellerId,
                                                                     ProductManagementSearchDto searchDto,
                                                                     int page) {
        Pageable firstPageable = PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "created"));
        Page<ProductManagementListDto> firstPage = productService.getMyProducts(sellerId, searchDto, firstPageable);
        long totalElements = firstPage.getTotalElements();

        if (totalElements == 0) {
            return new PageImpl<>(Collections.emptyList(), PageRequest.of(page, 10), 0);
        }

        int fetchSize = (int) Math.min(Integer.MAX_VALUE, Math.max(totalElements, 1L));
        Pageable fetchAllPageable = PageRequest.of(0, fetchSize, Sort.by(Sort.Direction.DESC, "created"));
        Page<ProductManagementListDto> productPage = productService.getMyProducts(sellerId, searchDto, fetchAllPageable);

        List<ProductManagementListDto> sortedProducts = new ArrayList<>(productPage.getContent());

        sortedProducts.forEach(product -> {
            Long requestedEstimateCount =
                    estimateRepository.countByProductIdAndEstimateStatus(product.getId(), EstimateStatus.REQUESTED);

            product.setRequestedEstimateCount(requestedEstimateCount);
        });

        sortedProducts.sort(Comparator
                .comparing(ProductManagementListDto::getRequestedEstimateCount,
                        Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing(ProductManagementListDto::getId, Comparator.reverseOrder()));

        Pageable resultPageable = PageRequest.of(page, 10);
        int start = (int) resultPageable.getOffset();
        if (start >= sortedProducts.size()) {
            return new PageImpl<>(Collections.emptyList(), resultPageable, sortedProducts.size());
        }

        int end = Math.min(start + resultPageable.getPageSize(), sortedProducts.size());
        List<ProductManagementListDto> pageContent = sortedProducts.subList(start, end);

        return new PageImpl<>(pageContent, resultPageable, sortedProducts.size());
    }

    // 견적서 상세 조회(판매자)
    @Transactional
    public EstimateDto findSellerEstimateDetail(Long estimateId, String sellerEmail) {
        Estimate estimate = estimateRepository.findById(estimateId)
                .orElseThrow(() -> new IllegalArgumentException("견적서를 찾을 수 없습니다."));

        if (!estimate.getSeller().getEmail().equals(sellerEmail)) {
            throw new IllegalArgumentException("해당 견적서를 조회할 권한이 없습니다.");
        }


        List<EstimateItem> estimateItems = estimateItemRepository.findByEstimateId(estimateId);
        boolean multiDelivery = estimateItems.stream()
                .anyMatch(EstimateItem::isMultideliveryOptionEnabled);

        List<EstimateItemDto> itemDtos = estimateItems.stream()
                .map(item -> EstimateItemDto.builder()
                        .id(item.getId())
                        .estimateId(item.getEstimateId())
                        .productId(item.getProductId())
                        .productName(resolveEstimateItemProductDisplayName(item))
                        .productDisplayName(resolveEstimateItemProductDisplayName(item))
                        .quantity(item.getQuantity())
                        .productTotalPrice(item.getProductTotalPrice())
                        .optionAddPrice(item.getOptionAddPrice())
                        .optionTotalPrice(item.getOptionTotalPrice())
                        .snapshotOption(item.getSnapshotOption())
                        .snapshotOpValueIds(item.getSnapshotOpValueIds())
                        .optionSummary(buildEstimateItemOptionSummary(item))
                        .build())
                .toList();

        return Todto(estimate)
                .items(itemDtos)
                .multiDelivery(multiDelivery)
                .resubmit(false)
                .build();
    }

    @Transactional(readOnly = true)
    public List<EstimateRequestHistoryDto> findRequestHistories(Long estimateId,
                                                                String userEmail,
                                                                String viewerRole,
                                                                String requestType) {
        Estimate estimate = estimateRepository.findById(estimateId)
                .orElseThrow(() -> new IllegalArgumentException("견적서를 찾을 수 없습니다."));

        boolean buyerMatched = estimate.getBuyer() != null && estimate.getBuyer().getEmail().equals(userEmail);
        boolean sellerMatched = estimate.getSeller() != null && estimate.getSeller().getEmail().equals(userEmail);

        if (!buyerMatched && !sellerMatched) {
            throw new IllegalArgumentException("잘못된 매칭입니다.");
        }

        if (false) {
            if (!estimate.getBuyer().getEmail().equals(userEmail)) {
                throw new IllegalArgumentException("해당 견적서를 조회할 권한이 없습니다.");
            }
        } else if (false) {
            if (!estimate.getSeller().getEmail().equals(userEmail)) {
                throw new IllegalArgumentException("해당 견적서를 조회할 권한이 없습니다.");
            }
        } else if (false) {
            throw new IllegalArgumentException("잘못된 조회 요청입니다.");
        }

        List<EstimateHistory> histories = estimateHistoryRepository.findByEstimateIdOrderByCreatedAtAsc(estimateId);
        List<EstimateRequestHistoryDto> result = new ArrayList<>();
        String previousBuyerNote = null;
        String previousSellerNote = null;
        boolean includeBuyer = !"SELLER".equalsIgnoreCase(requestType);
        boolean includeSeller = !"BUYER".equalsIgnoreCase(requestType);

        for (EstimateHistory history : histories) {
            if (includeBuyer) {
                String buyerNote = history.getRequestNote();
                if (buyerNote != null && !buyerNote.isBlank() && !buyerNote.equals(previousBuyerNote)) {
                    result.add(EstimateRequestHistoryDto.builder()
                            .actorRole(history.getActorRole())
                            .requestType("BUYER")
                            .note(buyerNote)
                            .actionType(history.getActionType())
                            .createdAt(history.getCreatedAt())
                            .build());
                    previousBuyerNote = buyerNote;
                }
            }

            if (includeSeller) {
                String sellerNote = history.getSellerNote();
                if (sellerNote != null && !sellerNote.isBlank() && !sellerNote.equals(previousSellerNote)) {
                    result.add(EstimateRequestHistoryDto.builder()
                            .actorRole(history.getActorRole())
                            .requestType("SELLER")
                            .note(sellerNote)
                            .actionType(history.getActionType())
                            .createdAt(history.getCreatedAt())
                            .build());
                    previousSellerNote = sellerNote;
                }
            }
        }

        result.sort(Comparator.comparing(EstimateRequestHistoryDto::getCreatedAt, Comparator.nullsLast(Comparator.naturalOrder())).reversed());
        return result;
    }

    // 견적서 승인
    @Transactional
    public void approveEstimate(Long estimateId, EstimateDto estimateDto, String sellerEmail) {
        Estimate estimate = estimateRepository.findById(estimateId)
                .orElseThrow(() -> new IllegalArgumentException("견적서를 찾을 수 없습니다."));

        if (!estimate.getSeller().getEmail().equals(sellerEmail)) {
            throw new IllegalArgumentException("해당 견적서를 승인할 권한이 없습니다.");
        }

        if (estimate.getEstimateStatus() == EstimateStatus.APPROVED) {
            throw new IllegalArgumentException("이미 승인된 견적서입니다.");
        }

        if (estimate.getEstimateStatus() == EstimateStatus.WITHDRAWN) {
            throw new IllegalArgumentException("철회된 견적서는 승인할 수 없습니다.");
        }

        if (estimate.getEstimateStatus() != EstimateStatus.REQUESTED
                && estimate.getEstimateStatus() != EstimateStatus.PROPOSED) {
            throw new IllegalArgumentException("현재 상태에서는 승인할 수 없습니다.");
        }

        estimate.setCompanyName(estimateDto.getCompanyName());
        estimate.setManagerName(estimateDto.getManagerName());
        estimate.setEmail(estimateDto.getEmail());
        estimate.setPhone(estimateDto.getPhone());
        estimate.setRequestNote(estimateDto.getRequestNote());
        estimate.setSellerNote(estimateDto.getSellerNote());

        if (estimateDto.getScheduleAt() != null) {
            estimate.setScheduleAt(estimateDto.getScheduleAt().atStartOfDay());
        }

        estimate.setUnitPrice(estimateDto.getUnitPrice());
        estimate.setSupplyPrice(estimateDto.getSupplyPrice());
        estimate.setVat(estimateDto.getVat());
        estimate.setFinalTotalPrice(resolveEstimateFinalTotalPrice(estimateDto));
        estimate.setSalePercent(estimateDto.getSalePercent());
        estimate.setSalePrice(estimateDto.getSalePrice());
        estimate.setSellerSalePrice(estimateDto.getSellerSalePrice() != null ? estimateDto.getSellerSalePrice() : 0);
        estimate.setSaleUnitPrice(estimateDto.getSaleUnitPrice());
        estimate.setTotalQuantity(estimateDto.getTotalQuantity());

        validatePersistedEstimateAmounts(estimate);

        if (estimateDto.getMultiDelivery() != null) {
            List<EstimateItem> estimateItems = estimateItemRepository.findByEstimateId(estimateId);
            for (EstimateItem item : estimateItems) {
                item.setMultideliveryOptionEnabled(Boolean.TRUE.equals(estimateDto.getMultiDelivery()));
            }
        }

        estimate.setEstimateStatus(EstimateStatus.APPROVED);
        estimate.setSellerRespondedAt(LocalDateTime.now());

        saveEstimateHistory(estimate, "SELLER_APPROVED", "SELLER", estimate.getSeller().getId());
        notifyBuyerEstimateStatusChanged(
                estimate,
                "견적서가 승인되었습니다.",
                "판매자가 견적서를 승인했습니다. 주문서 작성이 가능합니다."
        );
    }



    // 견적서 반려
    @Transactional
    public void rejectEstimate(Long estimateId, String sellerEmail, String reason) {
        Estimate estimate = estimateRepository.findById(estimateId)
                .orElseThrow(() -> new IllegalArgumentException("견적서를 찾을 수 없습니다."));

        if (!estimate.getSeller().getEmail().equals(sellerEmail)) {
            throw new IllegalArgumentException("해당 견적서를 반려할 권한이 없습니다.");
        }

        if (estimate.getEstimateStatus() != EstimateStatus.REQUESTED
                && estimate.getEstimateStatus() != EstimateStatus.PROPOSED) {
            throw new IllegalArgumentException("현재 상태에서는 반려할 수 없습니다.");
        }

        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("반려 사유는 필수입니다.");
        }

        estimate.setEstimateStatus(EstimateStatus.REJECTED);
        estimate.setDescription(reason);
        estimate.setSellerRespondedAt(java.time.LocalDateTime.now());
        saveEstimateHistory(estimate, "SELLER_REJECTED", "SELLER", estimate.getSeller().getId());
        notifyBuyerEstimateStatusChanged(
                estimate,
                "견적서가 반려되었습니다.",
                "판매자가 견적서를 반려했습니다. 반려 사유를 확인해주세요."
        );

    }

    // 견적서 제안(판매자)
    // 견적서 제안(판매자)
    @Transactional
    public void proposeEstimate(Long estimateId,
                                String sellerEmail,
                                EstimateDto estimateDto) {

        Estimate estimate = estimateRepository.findById(estimateId)
                .orElseThrow(() -> new IllegalArgumentException("견적서를 찾을 수 없습니다."));

        if (!estimate.getSeller().getEmail().equals(sellerEmail)) {
            throw new IllegalArgumentException("해당 견적서에 제안할 권한이 없습니다.");
        }

        if (estimate.getEstimateStatus() != EstimateStatus.REQUESTED) {
            throw new IllegalArgumentException("현재 상태에서는 제안할 수 없습니다.");
        }

        String proposalReason = estimateDto.getSellerNote();

        int totalPrice = estimate.getTotalPrice() != null
                ? estimate.getTotalPrice()
                : 0;

        int sellerSalePrice = estimateDto.getSellerSalePrice() != null
                ? estimateDto.getSellerSalePrice()
                : 0;

        if (sellerSalePrice < 0) {
            throw new IllegalArgumentException("판매자 할인 금액은 0원 이상이어야 합니다.");
        }

        if (sellerSalePrice > totalPrice) {
            throw new IllegalArgumentException("판매자 할인 금액은 합계금액을 초과할 수 없습니다.");
        }

        int finalTotalPrice = totalPrice - sellerSalePrice;

        estimate.setSellerSalePrice(sellerSalePrice);
        estimate.setFinalTotalPrice(finalTotalPrice);

        Boolean multiDelivery = estimateDto.getMultiDelivery();

        if (multiDelivery != null) {
            List<EstimateItem> estimateItems = estimateItemRepository.findByEstimateId(estimateId);

            for (EstimateItem item : estimateItems) {
                item.setMultideliveryOptionEnabled(Boolean.TRUE.equals(multiDelivery));
            }
        }

        estimate.setEstimateStatus(EstimateStatus.PROPOSED);
        estimate.setSellerNote(proposalReason);
        estimate.setSellerRespondedAt(java.time.LocalDateTime.now());

        saveEstimateHistory(estimate, "SELLER_PROPOSED", "SELLER", estimate.getSeller().getId()
        );
        notifyBuyerEstimateStatusChanged(
                estimate,
                "견적서 제안이 도착했습니다.",
                "판매자가 견적서를 제안했습니다. 제안 내용을 확인해주세요."
        );
    }


    // 구매자의 견적서 제안 승인
    @Transactional
    public void confirmProposedEstimate(Long estimateId, String buyerEmail) {
        Estimate estimate = estimateRepository.findById(estimateId)
                .orElseThrow(() -> new IllegalArgumentException("견적서를 찾을 수 없습니다."));

        if (!estimate.getBuyer().getEmail().equals(buyerEmail)) {
            throw new IllegalArgumentException("해당 견적서를 승인할 권한이 없습니다.");
        }

        if (estimate.getEstimateStatus() != EstimateStatus.PROPOSED) {
            throw new IllegalArgumentException("제안 상태의 견적서만 승인할 수 있습니다.");
        }
        validatePersistedEstimateAmounts(estimate);

        estimate.setEstimateStatus(EstimateStatus.APPROVED);
        estimate.setBuyerConfirmedAt(java.time.LocalDateTime.now());
        saveEstimateHistory(estimate, "BUYER_CONFIRMED", "BUYER", estimate.getBuyer().getId());

    }

    // 구매자 견적서 재요청
    @Transactional
    public Long resubmitEstimate(EstimateDto estimateDto, String buyerEmail) {
        if (estimateDto == null || estimateDto.getEstimateId() == null) {
            throw new IllegalArgumentException("재요청할 견적서 정보가 없습니다.");
        }

        Estimate estimate = estimateRepository.findById(estimateDto.getEstimateId())
                .orElseThrow(() -> new IllegalArgumentException("견적서를 찾을 수 없습니다."));

        if (!estimate.getBuyer().getEmail().equals(buyerEmail)) {
            throw new IllegalArgumentException("해당 견적서를 수정할 권한이 없습니다.");
        }

        if (estimate.getEstimateStatus() != EstimateStatus.REJECTED
                && estimate.getEstimateStatus() != EstimateStatus.PROPOSED) {
            throw new IllegalArgumentException("현재 상태에서는 재요청할 수 없습니다.");
        }


        Product product = productRepository.findById(estimateDto.getProduct().getProductId())
                .orElseThrow(() -> new IllegalArgumentException("상품을 찾을 수 없습니다."));

        Member buyer = memberRepository.findByEmail(buyerEmail)
                .orElseThrow(() -> new IllegalArgumentException("구매자를 찾을 수 없습니다."));

        validateEstimateItems(estimateDto);
        validateEstimateAmounts(estimateDto);
        boolean multiDeliveryEnabled = Boolean.TRUE.equals(estimateDto.getMultiDelivery());

        // 단가
        Integer unitPrice = estimateDto.getProduct().getUnitPrice();
        Integer salePercent = buyer.getBuyerGrade().getBenefit();
        // 할인된 단가
        Integer saleUnitPrice = Math.round(unitPrice * (1 - salePercent / 100.0f));
        // 총 할인가
        Integer salePrice = (unitPrice - saleUnitPrice) * estimateDto.getProduct().getTotalQuantity();
        Integer totalPrice = calculateEstimateTotalPrice(estimateDto.getProduct());
        // 부가세
        Integer vat = Math.round(estimateDto.getProduct().getSupplyPrice() * (0.1f));

        estimate.setProductName(product.getName());
        estimate.setProductDisplayName(resolveProductDisplayName(product));
        estimate.setNation(resolveProductNation(product));
        estimate.setProductImg(product.getMainImg());
        estimate.setUnitPrice(unitPrice);
        estimate.setSupplyPrice(estimateDto.getSupplyPrice());
        estimate.setVat(estimateDto.getVat());
        estimate.setTotalPrice(totalPrice);
        estimate.setFinalTotalPrice(totalPrice);
        estimate.setSalePercent(salePercent);
        estimate.setSalePrice(salePrice);
        estimate.setTotalQuantity(estimateDto.getTotalQuantity());
        estimate.setVat(vat);
        estimate.setSellerSalePrice(0);
        estimate.setCompanyName(estimateDto.getCompanyName());
        estimate.setManagerName(estimateDto.getManagerName());
        estimate.setEmail(estimateDto.getEmail());
        estimate.setPhone(estimateDto.getPhone());
        estimate.setRequestNote(estimateDto.getRequestNote());
        estimate.setScheduleAt(estimateDto.getScheduleAt().atStartOfDay());
        estimate.setSaleUnitPrice(estimateDto.getSaleUnitPrice());

        estimate.setDescription(null);
        estimate.setEstimateStatus(EstimateStatus.REQUESTED);
        estimate.setSellerRespondedAt(null);
        estimate.setBuyerConfirmedAt(null);

        estimateItemRepository.deleteAll(estimateItemRepository.findByEstimateId(estimate.getEstimateId()));

        List<EstimateItem> estimateItems;

        if (estimateDto.getProduct().getOptions() == null || estimateDto.getProduct().getOptions().isEmpty()) {
            estimateItems = List.of(
                    EstimateItem.builder()
                            .estimateId(estimate.getEstimateId())
                            .productId(product.getId())
                            .productName(product.getName())
                            .productDisplayName(resolveProductDisplayName(product))
                            .quantity(estimateDto.getProduct().getTotalQuantity())
                            .productTotalPrice(saleUnitPrice * estimateDto.getProduct().getTotalQuantity())
                            .optionAddPrice(0)
                            .optionTotalPrice(0)
                            .snapshotOption("[]")
                            .snapshotOpValueIds("[]")
                            .multideliveryOptionEnabled(multiDeliveryEnabled)
                            .build()
            );
        } else {
            estimateItems = estimateDto.getProduct().getOptions().stream()
                    .map(option -> {
                        ProductOption productOption = productOptionRepository.findById(option.getProductOptionId())
                                .orElseThrow(() -> new IllegalArgumentException("옵션 정보를 찾을 수 없습니다."));

                        return EstimateItem.builder()
                                .estimateId(estimate.getEstimateId())
                                .productId(product.getId())
                                .productName(product.getName())
                                .productDisplayName(resolveProductDisplayName(product))
                                .quantity(option.getQuantity())
                                .productTotalPrice(saleUnitPrice * option.getQuantity())
                                .optionAddPrice(option.getOptionAddPrice() != null ? option.getOptionAddPrice() : 0)
                                .optionTotalPrice(option.getOptionTotalPrice() != null ? option.getOptionTotalPrice() : 0)
                                .snapshotOption(toJsonString(buildSnapshotOptions(productOption)))
                                .snapshotOpValueIds(toJsonString(productOption.getOptionValueIds()))
                                .multideliveryOptionEnabled(multiDeliveryEnabled)
                                .build();
                    })
                    .toList();

        }



        estimateItemRepository.saveAll(estimateItems);
        saveEstimateHistory(estimate, "BUYER_RESUBMITTED", "BUYER", estimate.getBuyer().getId());

        return estimate.getEstimateId();
    }

    // 구매자 철회
    @Transactional
    public void withdrawEstimate(Long estimateId, String buyerEmail) {
        Estimate estimate = estimateRepository.findById(estimateId)
                .orElseThrow(() -> new IllegalArgumentException("견적서를 찾을 수 없습니다."));

        if (!estimate.getBuyer().getEmail().equals(buyerEmail)) {
            throw new IllegalArgumentException("해당 견적서를 철회할 권한이 없습니다.");
        }

        if (estimate.getEstimateStatus() == EstimateStatus.WITHDRAWN) {
            throw new IllegalArgumentException("이미 철회된 견적서입니다.");
        }

        if (ordermentRepository.existsByEstimateId(estimate.getEstimateId())) {
            throw new IllegalArgumentException("이미 주문이 생성된 견적서는 주문취소할 수 없습니다.");
        }

        estimate.setEstimateStatus(EstimateStatus.WITHDRAWN);
    }


    @Transactional
    private String resolveSnapshotOption(EstimateItemDto item) {
        if (item.getSnapshotOption() == null || item.getSnapshotOption().isBlank()) {
            return "[]";
        }
        return item.getSnapshotOption();
    }

    private String resolveSnapshotOpValueIds(EstimateItemDto item) {
        if (item.getSnapshotOpValueIds() == null || item.getSnapshotOpValueIds().isBlank()) {
            return "[]";
        }
        return item.getSnapshotOpValueIds();
    }

    // 주문 가능한 견적인지 검증
    @Transactional(readOnly = true)
    public Estimate validateEstimateForOrder(Long estimateId, Long buyerId) {
        Estimate estimate = estimateRepository.findById(estimateId)
                .orElseThrow(() -> new IllegalArgumentException("견적서를 찾을 수 없습니다."));

        if (estimate.getBuyer() == null || !estimate.getBuyer().getId().equals(buyerId)) {
            throw new IllegalArgumentException("해당 견적서를 조회할 권한이 없습니다.");
        }

        if (estimate.getEstimateStatus() != EstimateStatus.APPROVED) {
            throw new IllegalArgumentException("승인된 견적서만 주문서로 이동할 수 있습니다.");
        }

        if (ordermentRepository.existsByEstimateId(estimate.getEstimateId())) {
            throw new IllegalArgumentException("이미 생성된 주문서가 있습니다.");
        }

        validatePersistedEstimateAmounts(estimate);

        return estimate;
    }


    // 견적서 검증
    @Transactional(readOnly = true)
    public boolean isOrderAvailable(Long estimateId, Long buyerId) {
        Estimate estimate = estimateRepository.findById(estimateId).orElse(null);

        if (estimate == null) {
            return false;
        }

        if (estimate.getBuyer() == null || !estimate.getBuyer().getId().equals(buyerId)) {
            return false;
        }

        if (estimate.getEstimateStatus() != EstimateStatus.APPROVED) {
            return false;
        }

        return !ordermentRepository.existsByEstimateId(estimate.getEstimateId());
    }

    @Transactional
    private void validateEstimateItems(EstimateDto dto) {
        if (dto.getProduct() == null) {
            throw new IllegalArgumentException("상품 정보가 없습니다.");
        }

        if (dto.getProduct().getProductId() == null) {
            throw new IllegalArgumentException("상품 정보가 올바르지 않습니다.");
        }
        List<EstimateOptionRequestDto> options = dto.getProduct().getOptions();
        if (options == null) {
            options = List.of();
            dto.getProduct().setOptions(options);
        }


        int totalQuantity = 0;

        for (EstimateOptionRequestDto option : options) {
            if (option.getQuantity() == null || option.getQuantity() < 1) {
                throw new IllegalArgumentException("수량은 1 이상이어야 합니다.");
            }

            if (option.getOptionAddPrice() == null) {
                option.setOptionAddPrice(0);
            }

            if (option.getOptionTotalPrice() == null) {
                option.setOptionTotalPrice(0);
            }

            if (option.getProductOptionId() == null) {
                if (option.getOptionAddPrice() != 0 || option.getOptionTotalPrice() != 0) {
                    throw new IllegalArgumentException("옵션 없는 상품의 옵션 금액이 올바르지 않습니다.");
                }
            } else {
                ProductOption productOption = productOptionRepository.findById(option.getProductOptionId())
                        .orElseThrow(() -> new EntityNotFoundException("옵션 정보를 찾을 수 없습니다."));

                if (!productOption.getProduct().getId().equals(dto.getProduct().getProductId())) {
                    throw new IllegalArgumentException("해당 상품의 옵션이 아닙니다.");
                }

                int expectedOptionAddPrice = productOption.getAddPrice() != null ? productOption.getAddPrice() : 0;
                if (!option.getOptionAddPrice().equals(expectedOptionAddPrice)) {
                    throw new IllegalArgumentException("옵션 추가금액이 일치하지 않습니다.");
                }

                int expectedOptionTotalPrice = expectedOptionAddPrice * option.getQuantity();
                if (!option.getOptionTotalPrice().equals(expectedOptionTotalPrice)) {
                    throw new IllegalArgumentException("옵션 총액이 일치하지 않습니다.");
                }
            }

            totalQuantity += option.getQuantity();
        }



    }


    private List<OrderSelectionRequestDto> parseSelections(String raw) {
        try {
            if (raw == null || raw.isBlank() || "[]".equals(raw)) {
                return List.of();
            }
            return Arrays.asList(objectMapper.readValue(raw, OrderSelectionRequestDto[].class));
        } catch (Exception e) {
            throw new IllegalArgumentException("옵션 선택 정보 형식이 올바르지 않습니다.");
        }
    }


    // 금액 검증
    @Transactional
    private void validateEstimateAmounts(EstimateDto dto) {
        if (dto.getProduct() == null) {
            throw new IllegalArgumentException("상품 정보가 없습니다.");
        }

        Integer unitPrice = dto.getProduct().getUnitPrice();
        Integer salePercent = dto.getProduct().getSalePercent();
        Integer totalQuantity = dto.getProduct().getTotalQuantity();
        Integer supplyPrice = dto.getProduct().getSupplyPrice();
        Integer totalPrice = dto.getProduct().getFinalTotalPrice() != null
                ? dto.getProduct().getFinalTotalPrice()
                : dto.getProduct().getTotalPrice();

        if (unitPrice == null || unitPrice < 0) {
            throw new IllegalArgumentException("정가가 올바르지 않습니다.");
        }

        if (salePercent == null || salePercent < 0) {
            throw new IllegalArgumentException("할인율이 올바르지 않습니다.");
        }

        if (totalQuantity == null || totalQuantity < 1) {
            throw new IllegalArgumentException("총 수량이 올바르지 않습니다.");
        }

        int saleUnitPrice = Math.round(unitPrice * (1 - salePercent / 100.0f));
        int expectedSalePrice = (unitPrice - saleUnitPrice) * totalQuantity;
        if (dto.getProduct().getSalePrice() == null || !dto.getProduct().getSalePrice().equals(expectedSalePrice)) {
            throw new IllegalArgumentException("할인 적용 단가가 일치하지 않습니다.");
        }

        List<EstimateOptionRequestDto> options = dto.getProduct().getOptions();
        int calculatedSupplyPrice = 0;

        if (options == null || options.isEmpty()) {
            calculatedSupplyPrice = saleUnitPrice * totalQuantity;
        } else {
            for (EstimateOptionRequestDto option : options) {
                int quantity = option.getQuantity() != null ? option.getQuantity() : 0;
                int optionAddPrice = option.getOptionAddPrice() != null ? option.getOptionAddPrice() : 0;
                int optionTotalPrice = option.getOptionTotalPrice() != null ? option.getOptionTotalPrice() : 0;

                int expectedProductTotalPrice = saleUnitPrice * quantity;
                int expectedOptionTotalPrice = optionAddPrice * quantity;

                if (optionTotalPrice != expectedOptionTotalPrice) {
                    throw new IllegalArgumentException("옵션 금액 합계가 일치하지 않습니다.");
                }

                calculatedSupplyPrice += expectedProductTotalPrice + expectedOptionTotalPrice;
            }
        }


        if (supplyPrice == null || !supplyPrice.equals(calculatedSupplyPrice)) {
            throw new IllegalArgumentException("공급가액 합계가 일치하지 않습니다.");
        }

        int expectedVat = Math.round(supplyPrice * 0.1f);
        int expectedTotalPrice = supplyPrice + expectedVat;

        if (totalPrice == null || !totalPrice.equals(expectedTotalPrice)) {
            throw new IllegalArgumentException("총 금액이 일치하지 않습니다.");
        }
    }


    private EstimateDto toEstimateDto(Estimate estimate) {
        return Todto(estimate).build();
    }


    private String fallbackSnapshotOption(String rawGroups) {
        if (rawGroups == null || rawGroups.isBlank() || "[]".equals(rawGroups.trim())) {
            return "옵션정보 없음";
        }

        try {
            String normalizedGroups = rawGroups;

            if (normalizedGroups.startsWith("\"") && normalizedGroups.endsWith("\"")) {
                normalizedGroups = objectMapper.readValue(normalizedGroups, String.class);
            }

            JsonNode node = objectMapper.readTree(normalizedGroups);
            JsonNode arr = node.isTextual() ? objectMapper.readTree(node.asText()) : node;
            List<String> groups = new ArrayList<>();

            if (arr.isArray()) {
                for (JsonNode item : arr) {
                    String value = null;
                    if (item.isTextual()) {
                        value = item.asText();
                    } else if (item.hasNonNull("optionValueName")) {
                        value = item.get("optionValueName").asText();
                    }

                    if (value != null && !value.isBlank()) {
                        groups.add(value);
                    }
                }
            }

            if (groups.isEmpty()) {
                return "옵션정보 없음";
            }

            return String.join(" / ", groups);
        } catch (Exception e) {
            return "옵션정보 없음";
        }
    }

    private String buildEstimateItemOptionSummary(EstimateItem item) {
        String rawSelections = item.getSnapshotOpValueIds();
        String rawGroups = item.getSnapshotOption();

        if (rawSelections == null || rawSelections.isBlank() || "[]".equals(rawSelections.trim())) {
            return fallbackSnapshotOption(rawGroups);
        }

        try {
            String normalizedSelections = rawSelections;
            if (normalizedSelections.startsWith("\"") && normalizedSelections.endsWith("\"")) {
                normalizedSelections = objectMapper.readValue(normalizedSelections, String.class);
            }

            String normalizedGroups = rawGroups;
            if (normalizedGroups != null && normalizedGroups.startsWith("\"") && normalizedGroups.endsWith("\"")) {
                normalizedGroups = objectMapper.readValue(normalizedGroups, String.class);
            }

            List<OrderSelectionRequestDto> selections = Arrays.asList(
                    objectMapper.readValue(normalizedSelections, OrderSelectionRequestDto[].class)
            );

            final List<String> groupNames = (normalizedGroups != null && !normalizedGroups.isBlank())
                    ? Arrays.asList(objectMapper.readValue(normalizedGroups, String[].class))
                    : List.of();

            String summary = selections.stream()
                    .map(selection -> buildEstimateSelectionSummary(selection, groupNames))
                    .filter(text -> text != null && !text.isBlank())
                    .collect(Collectors.joining(", "));

            if (summary.isBlank()) {
                return fallbackSnapshotOption(rawGroups);
            }

            return summary;


        } catch (Exception e) {
            return fallbackSnapshotOption(rawGroups);
        }
    }

    private String buildEstimateSelectionSummary(OrderSelectionRequestDto selection, List<String> groupNames) {
        List<Long> optionValueIds = selection.getOptionValueIds();

        if (optionValueIds == null || optionValueIds.isEmpty()) {
            return "옵션정보 없음";
        }

        Map<Long, OptionValue> optionValueMap = optionValueRepository.findAllById(optionValueIds).stream()
                .collect(Collectors.toMap(OptionValue::getId, Function.identity()));

        List<String> parts = new ArrayList<>();

        for (int i = 0; i < optionValueIds.size(); i++) {
            Long id = optionValueIds.get(i);
            OptionValue optionValue = optionValueMap.get(id);

//            String groupName = groupNames.size() > i ? groupNames.get(i) : "옵션";
            String valueName = optionValue != null ? optionValue.getValue() : "옵션 " + id;

//            parts.add(groupName + " : " + valueName);
            parts.add(valueName);
        }

        int quantity = selection.getQuantity() != null ? selection.getQuantity() : 0;

        return String.join(" / ", parts) + " / 수량 " + quantity + "개";
    }


    //dto 빌더
    private String resolveProductDisplayName(Product product) {
        if (product == null) {
            return null;
        }
        if (product.getDisplayName() != null && !product.getDisplayName().isBlank()) {
            return product.getDisplayName();
        }
        return product.getName();
    }

    private String resolveProductNation(Product product) {
        if (product == null || product.getNation() == null || product.getNation().isBlank()) {
            return "KR";
        }
        return product.getNation();
    }

    private String resolveEstimateProductDisplayName(Estimate estimate) {
        if (estimate == null) {
            return null;
        }
        if (estimate.getProductDisplayName() != null && !estimate.getProductDisplayName().isBlank()) {
            return estimate.getProductDisplayName();
        }
        return estimate.getProductName();
    }

    private String resolveEstimateItemProductDisplayName(EstimateItem item) {
        if (item == null) {
            return null;
        }
        if (item.getProductDisplayName() != null && !item.getProductDisplayName().isBlank()) {
            return item.getProductDisplayName();
        }
        return item.getProductName();
    }

    private EstimateDto.EstimateDtoBuilder Todto(Estimate estimate) {
        return EstimateDto.builder()
                .estimateId(estimate.getEstimateId())
                .productId(estimate.getProduct() != null ? estimate.getProduct().getId() : null)
                .productName(resolveEstimateProductDisplayName(estimate))
                .productDisplayName(resolveEstimateProductDisplayName(estimate))
                .nation(estimate.getNation())
                .productImg(estimate.getProductImg())
                .unitPrice(estimate.getUnitPrice())
                .salePercent(estimate.getSalePercent())
                .saleUnitPrice(estimate.getSaleUnitPrice())
                .salePrice(estimate.getSalePrice())
                .sellerSalePrice(estimate.getSellerSalePrice())
                .totalQuantity(estimate.getTotalQuantity())
                .supplyPrice(estimate.getSupplyPrice())
                .vat(estimate.getVat())
                .totalPrice(estimate.getTotalPrice())
                .finalTotalPrice(estimate.getFinalTotalPrice())
                .companyName(estimate.getCompanyName())
                .managerName(estimate.getManagerName())
                .email(estimate.getEmail())
                .phone(estimate.getPhone())
                .requestNote(estimate.getRequestNote())
                .description(estimate.getDescription())
                .sellerNote(estimate.getSellerNote())
                .estimateStatus(estimate.getEstimateStatus())
                .createdAt(estimate.getCreatedAt() != null ? LocalDate.from(estimate.getCreatedAt()) : null)
                .sellerRespondedAt(estimate.getSellerRespondedAt() != null ? LocalDate.from(estimate.getSellerRespondedAt()) : null)
                .buyerConfirmedAt(estimate.getBuyerConfirmedAt() != null ? LocalDate.from(estimate.getBuyerConfirmedAt()) : null)
                .updatedAt(estimate.getUpdatedAt() != null ? LocalDate.from(estimate.getUpdatedAt()) : null)
                .scheduleAt(estimate.getScheduleAt() != null ? LocalDate.from(estimate.getScheduleAt()) : null);

    }

    // 히스토리 저장
    private void notifyBuyerEstimateStatusChanged(Estimate estimate, String title, String content) {
        if (estimate.getBuyer() == null || estimate.getBuyer().getEmail() == null || estimate.getBuyer().getEmail().isBlank()) {
            return;
        }

        notificationService.notifyUser(
                NotificationResponseDto.builder()
                        .targetEmail(estimate.getBuyer().getEmail())
                        .type("ESTIMATE")
                        .title(title)
                        .content(content)
                        .linkUrl("/mypage/quote/myQuotes")
                        .scope("PRIVATE")
                        .important(false)
                        .build()
        );
    }

    private void saveEstimateHistory(Estimate estimate, String actionType, String actorRole, Long actorId) {
        EstimateHistory history = EstimateHistory.builder()
                .estimateId(estimate.getEstimateId())
                .actionType(actionType)
                .actorRole(actorRole)
                .actorId(actorId)
                .estimateStatus(estimate.getEstimateStatus().name())
                .productId(estimate.getProduct().getId())
                .productName(estimate.getProductName())
                .productImg(estimate.getProductImg())
                .unitPrice(estimate.getUnitPrice())
                .saleUnitPrice(estimate.getSaleUnitPrice())
                .salePercent(estimate.getSalePercent())
                .salePrice(estimate.getSalePrice())
                .supplyPrice(estimate.getSupplyPrice())
                .vat(estimate.getVat())
                .totalPrice(estimate.getTotalPrice())
                .totalQuantity(estimate.getTotalQuantity())
                .companyName(estimate.getCompanyName())
                .managerName(estimate.getManagerName())
                .email(estimate.getEmail())
                .phone(estimate.getPhone())
                .requestNote(estimate.getRequestNote())
                .sellerNote(estimate.getSellerNote())
                .description(estimate.getDescription())
                .scheduleAt(estimate.getScheduleAt())
                .createdAt(LocalDateTime.now())
                .build();

        EstimateHistory savedHistory = estimateHistoryRepository.save(history);

        List<EstimateItem> items = estimateItemRepository.findByEstimateId(estimate.getEstimateId());

        List<EstimateHistoryItem> historyItems = items.stream()
                .map(item -> EstimateHistoryItem.builder()
                        .historyId(savedHistory.getHistoryId())
                        .estimateId(item.getEstimateId())
                        .productId(item.getProductId())
                        .productName(item.getProductName())
                        .productDisplayName(resolveEstimateItemProductDisplayName(item))
                        .quantity(item.getQuantity())
                        .productTotalPrice(item.getProductTotalPrice())
                        .optionAddPrice(item.getOptionAddPrice())
                        .optionTotalPrice(item.getOptionTotalPrice())
                        .snapshotOption(item.getSnapshotOption())
                        .snapshotOpValueIds(item.getSnapshotOpValueIds())
                        .multideliveryOptionEnabled(item.isMultideliveryOptionEnabled())
                        .build())
                .toList();

        estimateHistoryItemRepository.saveAll(historyItems);
    }

    private void validatePersistedEstimateAmounts(Estimate estimate) {
        List<EstimateItem> items = estimateItemRepository.findByEstimateId(estimate.getEstimateId());

        int itemSupplyPrice = items.stream()
                .mapToInt(item ->
                        (item.getProductTotalPrice() != null ? item.getProductTotalPrice() : 0)
                                + (item.getOptionTotalPrice() != null ? item.getOptionTotalPrice() : 0)
                )
                .sum();

        int supplyPrice = estimate.getSupplyPrice() != null ? estimate.getSupplyPrice() : 0;
        int vat = estimate.getVat() != null ? estimate.getVat() : 0;
        int totalPrice = estimate.getTotalPrice() != null ? estimate.getTotalPrice() : 0;
        int finalTotalPrice = estimate.getFinalTotalPrice() != null ? estimate.getFinalTotalPrice() : totalPrice;
        int sellerSalePrice = estimate.getSellerSalePrice() != null ? estimate.getSellerSalePrice() : 0;

        if (supplyPrice < 0 || vat < 0 || totalPrice < 0 || finalTotalPrice < 0 || sellerSalePrice < 0) {
            throw new IllegalArgumentException("견적 금액이 올바르지 않습니다.");
        }

        if (sellerSalePrice > totalPrice) {
            throw new IllegalArgumentException("판매자 추가 할인금액이 공급가액을 초과할 수 없습니다.");
        }

        if (supplyPrice != itemSupplyPrice) {
            throw new IllegalArgumentException("판매자 추가할인 적용 공급가액이 일치하지 않습니다.");
        }

        int expectedVat = Math.round(supplyPrice * 0.1f);
        if (vat != expectedVat) {
            throw new IllegalArgumentException("부가세가 일치하지 않습니다.");
        }

        if (finalTotalPrice != totalPrice - sellerSalePrice) {
            throw new IllegalArgumentException("최종 견적금액이 올바르지 않습니다.");
        }

    }

    private int calculateEstimateItemSupplyPrice(Long estimateId) {
        return estimateItemRepository.findByEstimateId(estimateId).stream()
                .mapToInt(item ->
                        (item.getProductTotalPrice() != null ? item.getProductTotalPrice() : 0)
                                + (item.getOptionTotalPrice() != null ? item.getOptionTotalPrice() : 0)
                )
                .sum();
    }

    private Integer resolveProductFinalTotalPrice(EstimateProductRequestDto product) {
        if (product == null) {
            return 0;
        }
        if (product.getFinalTotalPrice() != null) {
            return product.getFinalTotalPrice();
        }
        return product.getTotalPrice() != null ? product.getTotalPrice() : 0;
    }

    private Integer resolveEstimateFinalTotalPrice(EstimateDto estimateDto) {
        if (estimateDto == null) {
            return 0;
        }
        if (estimateDto.getFinalTotalPrice() != null) {
            return estimateDto.getFinalTotalPrice();
        }
        return estimateDto.getTotalPrice() != null ? estimateDto.getTotalPrice() : 0;
    }

    private int calculateEstimateTotalPrice(EstimateProductRequestDto product) {
        return resolveProductFinalTotalPrice(product);
    }

    // 견적서 요청 미응답 자동 상태 변경
    @Transactional
    public void changeExpiredRequestedEstimate() {
        // 7일전 이상
        LocalDateTime deadline = LocalDateTime.now().minusDays(7);

        // 대상은 견적서 상태가 REQUESTED인 것 중에서 판매자 응답일이 없거나 응답일이 deadline 이전인 것
        List<Estimate> targets = estimateRepository.findExpiredRequestedEstimates(
                EstimateStatus.REQUESTED,
                deadline
        );


        for (Estimate estimate : targets) {
            if (estimate.getEstimateStatus() != EstimateStatus.REQUESTED) {
                continue;
            }

            if (estimate.getSellerRespondedAt() != null) {
                continue;
            }

            estimate.setEstimateStatus(EstimateStatus.REJECTED);
            estimate.setDescription("판매자가 7일 이내 견적 요청에 응답하지 않아 자동 반려되었습니다.");
            estimate.setSellerRespondedAt(LocalDateTime.now());

            saveEstimateHistory(
                    estimate,
                    "AUTO_REJECTED_BY_TIMEOUT",
                    "SYSTEM",
                    0L
            );
        }
    }
    // 견적 승인 후 구매자가 일정 기간 주문/결제를 하지 않은 경우 자동 철회 처리
    @Transactional
    public void changeUnpaidOrderStatus() {
        LocalDateTime deadline = LocalDateTime.now().minusDays(7);

        List<Estimate> targets = estimateRepository.findExpiredApprovedEstimatesWithoutOrder(
                EstimateStatus.APPROVED,
                deadline
        );

        for (Estimate estimate : targets) {
            if (estimate.getEstimateStatus() != EstimateStatus.APPROVED) {
                continue;
            }

            if (ordermentRepository.existsByEstimateId(estimate.getEstimateId())) {
                continue;
            }

            estimate.setEstimateStatus(EstimateStatus.WITHDRAWN);
            estimate.setDescription("견적 승인 후 7일 이내 주문/결제가 진행되지 않아 자동 철회되었습니다.");

            saveEstimateHistory(
                    estimate,
                    "AUTO_WITHDRAWN_BY_PAYMENT_TIMEOUT",
                    "SYSTEM",
                    0L
            );
        }
    }

    // 전화번호인증
    private String onlyDigits(String value) {
        return value == null ? null : value.replaceAll("[^0-9]", "");
    }
}
