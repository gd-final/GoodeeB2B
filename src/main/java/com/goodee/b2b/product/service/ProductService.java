package com.goodee.b2b.product.service;

import com.goodee.b2b.category.Category;
import com.goodee.b2b.category.CategoryRepository;
import com.goodee.b2b.category.CategoryResponseDto;
import com.goodee.b2b.category.CategoryService;
import com.goodee.b2b.estimate.Estimate;
import com.goodee.b2b.estimate.EstimateRepository;
import com.goodee.b2b.estimate.EstimateStatus;
import com.goodee.b2b.file.FileResponseDto;
import com.goodee.b2b.file.FileService;
import com.goodee.b2b.file.FileUpload;
import com.goodee.b2b.file.FileUploadRepository;
import com.goodee.b2b.member.BuyerGradeRepository;
import com.goodee.b2b.member.Member;
import com.goodee.b2b.member.MemberRepository;
import com.goodee.b2b.product.*;
import com.goodee.b2b.product.dto.*;
import com.goodee.b2b.product.entity.OptionGroup;
import com.goodee.b2b.product.entity.OptionValue;
import com.goodee.b2b.product.entity.Product;
import com.goodee.b2b.product.entity.ProductOption;
import com.goodee.b2b.product.repository.OptionGroupRepository;
import com.goodee.b2b.product.repository.OptionValueRepository;
import com.goodee.b2b.product.repository.ProductOptionRepository;
import com.goodee.b2b.product.repository.ProductRepository;
import com.goodee.b2b.utils.exception.exs.ProductException;
import com.goodee.b2b.utils.exception.exs.ProductNotFoundException;
import com.goodee.b2b.utils.notification.NotificationResponseDto;
import com.goodee.b2b.utils.notification.NotificationService;
import com.goodee.b2b.utils.scheduler.QuartzService;
import com.goodee.b2b.utils.scheduler.SetOneTimeSchedulerDto;
import com.goodee.b2b.wishlist.WishlistRepository;
import com.goodee.b2b.wishlist.WishlistService;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductRepository productRepository;
    private final MemberRepository memberRepository;
    private final BuyerGradeRepository buyerGradeRepository;
    private final ProductOptionRepository productOptionRepository;
    private final FileUploadRepository fileUploadRepository;
    private final EstimateRepository estimateRepository;
    private final ProductHistoryService productHistoryService;
    private final CategoryService categoryService;
    private final CategoryRepository categoryRepository;
    private final FileService fileService;
    private final ProductValidationService productValidationService;
    private final ProductMapper productMapper;
    private final WishlistRepository wishlistRepository;
    private final WishlistService wishlistService;
    private final OptionGroupRepository optionGroupRepository;
    private final OptionValueRepository optionValueRepository;
    private final NotificationService notificationService;

    // 상품 목록 검색 - 구매자용
    public Page<ProductListDto> searchProducts(ProductSearchDto searchDto, Pageable pageable) {

        Integer discountRate = 0;
        Long memberId = null;

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();

        if (auth == null || !auth.isAuthenticated() || auth.getName().equals("anonymousUser")) {
            discountRate = buyerGradeRepository.findByGradeName("VIP")
                    .map(buyerGrade -> buyerGrade.getBenefit())
                    .orElse(0);
        } else {
            Member member = memberRepository.findByEmail(auth.getName())
                    .orElseThrow(() -> new RuntimeException("회원 없음"));

            discountRate = member.getBuyerGrade() != null
                    ? member.getBuyerGrade().getBenefit()
                    : 0;
            memberId = member.getId();
        }

        Page<ProductListQueryDto> queryResult = productRepository.searchProducts(searchDto, pageable, discountRate);

        final Long finalMemberId = memberId;
        final Set<Long> wishedIds;

        List<Long> productIds = queryResult.getContent()
                .stream()
                .map(ProductListQueryDto::getId)
                .toList();

        // 비로그인이거나 조회된 상품 없으면 IN절 실행 안 함
        if (finalMemberId != null && !productIds.isEmpty()) {
            wishedIds = wishlistRepository
                    .findWishedProductIdsByMember_IdAndProduct_IdIn(finalMemberId, productIds);
        } else {
            wishedIds = Set.of();
        }

        // QueryDto → ProductListDto 변환
        return queryResult.map(q -> ProductListDto.builder()
                .id(q.getId())
                .name(q.getName())
                .price(q.getPrice())
                .categoryCode(q.getCategoryCode())
                .categoryName(q.getCategoryName())
                .mainImg(q.getMainImg())
                .discountRate(q.getDiscountRate())
                .finalPrice(q.getFinalPrice())
                .wished(wishedIds.contains(q.getId()))
                .build());

    }

    // 상품 상세 조회 - 구매자용
    public ProductDetailDto getProduct(Long productId) {
        ProductDto2 productDto2 = productRepository.findProductById(productId)
                .orElseThrow(() -> new IllegalArgumentException("상품이 존재하지 않습니다."));
        List<FileResponseDto> mainImgs = fileService.getFiles("product", productId, "main");
        List<FileResponseDto> detailImgs = fileService.getFiles("product", productId, "detail");

        Integer discountRate = 0;
        Long memberId = null;
        Boolean wished = false;

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();

        if (auth == null || !auth.isAuthenticated() || auth.getName().equals("anonymousUser")) {
            discountRate = buyerGradeRepository.findByGradeName("VIP")
                    .map(buyerGrade -> buyerGrade.getBenefit())
                    .orElse(0);
        } else {
            Member member = memberRepository.findByEmail(auth.getName())
                    .orElseThrow(() -> new RuntimeException("회원 없음"));

            discountRate = member.getBuyerGrade() != null
                    ? member.getBuyerGrade().getBenefit()
                    : 0;
            memberId = member.getId();
        }

        Integer finalPrice = (int) Math.round(productDto2.getPrice() * (1 - discountRate / 100.0));

        wished = memberId != null && wishlistService.isWished(memberId, productId);

        List<QuantityPriceTierDto> quantityPriceTiers =
                (productDto2.getQuantityPriceTiers() == null || productDto2.getQuantityPriceTiers().isBlank())
                        ? List.of()
                        : productMapper.parseTiers(productDto2.getQuantityPriceTiers());


        List<OptionGroup> groups =
                optionGroupRepository.findByProduct_IdAndIsAvailableTrueOrderBySortNoAsc(productId);

        List<ProductDetailOptionGroupDto> optionGroups = groups.stream()
                .map(this::mapToProductDetailOptionGroupDto)
                .toList();

        List<ProductOption> productOptions =
                productOptionRepository.findByProduct_IdAndIsAvailableTrueOrderByIdAsc(productId);

        final Integer finalDiscountRate = discountRate;

        List<ProductDetailOptionCombinationDto> optionCombinations = productOptions.stream()
                .map(option -> mapToProductDetailOptionCombinationDto(option, productDto2.getPrice(), finalDiscountRate))
                .toList();

        List<ProductListDto> similarProducts =
                getSimilarProducts(productId, productDto2.getCategoryCode(), discountRate, memberId);

        return ProductDetailDto.builder()
                .id(productDto2.getId())
                .name(productDto2.getName())
                .tag(productDto2.getTag())

                .categoryId(productDto2.getCategoryId())
                .categoryName(productDto2.getCategoryName())
                .categoryCode(productDto2.getCategoryCode())

                .sellerName(productDto2.getSellerName())

                .price(productDto2.getPrice())
                .discountRate(discountRate)
                .discountedPrice(finalPrice)

                .moq(productDto2.getMoq())
                .salesCount(productDto2.getSalesCount())
                .viewCount(productDto2.getViewCount())

                .isOption(productDto2.getIsOption())
                .isAd(productDto2.getIsAd())
                .level(productDto2.getLevel())
                .nation(productDto2.getNation())

                .quantityPriceTiers(quantityPriceTiers)

                .optionGroups(optionGroups)
                .optionCombinations(optionCombinations)

                .wished(wished)
                .similarProducts(similarProducts)

                .created(productDto2.getCreated())
                .updated(productDto2.getUpdated())

                .mainImgs(mainImgs)
                .detailImgs(detailImgs)
                .build();
    }

    private List<ProductListDto> getSimilarProducts(Long productId, String categoryCode, Integer discountRate, Long memberId) {
        if (categoryCode == null || categoryCode.isBlank()) {
            return List.of();
        }

        List<ProductListDto> similarProducts = productRepository.findSimilarAdProducts(productId, categoryCode);

        if (similarProducts.isEmpty()) {
            return List.of();
        }

        Set<Long> wishedProductIds = Set.of();

        if (memberId != null) {
            List<Long> productIds = similarProducts.stream()
                    .map(ProductListDto::getId)
                    .toList();

            wishedProductIds = wishlistRepository.findWishedProductIdsByMember_IdAndProduct_IdIn(memberId, productIds);
        }

        int rate = discountRate != null ? discountRate : 0;

        for (ProductListDto dto : similarProducts) {
            dto.setDiscountRate(rate);
            dto.setFinalPrice((int) Math.round(dto.getPrice() * (1 - rate / 100.0)));
            dto.setWished(wishedProductIds.contains(dto.getId()));
        }

        return similarProducts;
    }

    // 광고 상품 20개 조회
    public List<ProductListDto> getAdProducts(Long memberId) {
        Member member = memberRepository.findById(memberId).orElseThrow(() -> new EntityNotFoundException("회원이 아닙니다."));
        int discountRate = member.getBuyerGrade() != null
                ? member.getBuyerGrade().getBenefit()
                : 0;
        List<Product> products = productRepository.findIsAdProductsLimit20(PageRequest.of(0, 20));
        List<Long> productIds = products.stream()
                .map(Product::getId).toList();
        Set<Long> wishedIds = (memberId != null && !productIds.isEmpty())
                ? wishlistRepository.findWishedProductIdsByMember_IdAndProduct_IdIn(memberId, productIds)
                : Collections.emptySet();

        return products.stream()
                .map(p -> mapToProductListDto(p, wishedIds, discountRate))
                .toList();
    }

    // 등록 폼 데이터 - 카테고리 목록만
    @Transactional(readOnly = true)
    @PreAuthorize("hasAnyAuthority('SELLER', 'FULL_RIGHT')")
    public ProductDto getCreateFormData() {
        return ProductDto.builder()
                .categories(categoryService.getAllCategories())
                .build();
    }

    // 수정 폼 데이터 - 상품 정보 + 카테고리 목록
    @Transactional(readOnly = true)
    @PreAuthorize("hasAnyAuthority('SELLER', 'FULL_RIGHT')")
    public ProductDto getEditFormData(Long productId, Long sellerId) {
        Product product = findMyProduct(productId, sellerId);
        List<FileUpload> files = fileUploadRepository
                .findByDomainTypeAndDomainIdInAndIsDeletedFalseOrderBySortNoAsc("product", List.of(productId));
        List<CategoryResponseDto> categories = categoryService.getAllCategories();

        ProductDto dto = productMapper.toDto(product,
                productMapper.parseTiers(product.getQuantityPriceTier()),
                productMapper.toOptionGroupDtos(
                        optionGroupRepository.findByProductIdWithValues(product.getId())
                ),
                productMapper.toOptionDtos(
                        productOptionRepository.findByProductId(product.getId())
                ),
                null,
                files);
        dto.setCategories(categories);
        return dto;
    }

    // 목록 조회 - 판매자용
    @Transactional(readOnly = true)
    @PreAuthorize("hasAnyAuthority('SELLER', 'FULL_RIGHT')")
    public Page<ProductManagementListDto> getMyProducts(Long sellerId,
                                                        ProductManagementSearchDto searchDto,
                                                        Pageable pageable) {
        List<Long> sellerIds = resolveSellerIds(sellerId);
        Page<ProductManagementListDto> page = productRepository.searchMyProducts(sellerIds, searchDto, pageable);
        if (!page.isEmpty())
            attachMainImg(page.getContent(), ProductManagementListDto::getId, ProductManagementListDto::setMainImg);
        return page;
    }

    // 목록 조회 - 관리자용
    @Transactional(readOnly = true)
    @PreAuthorize("hasAnyAuthority('ADMIN')")
    public Page<ProductManagementListDto> getAdminProducts(ProductManagementSearchDto searchDto,
                                                           Pageable pageable) {
        Page<ProductManagementListDto> page = productRepository.searchMyProducts(null, searchDto, pageable);
        if (!page.isEmpty())
            attachMainImg(page.getContent(), ProductManagementListDto::getId, ProductManagementListDto::setMainImg);
        return page;
    }

    @Transactional(readOnly = true)
    public Map<String, Long> getStatusCounts(Long sellerId) {
        List<Long> sellerIds = sellerId != null ? resolveSellerIds(sellerId) : null;
        Map<String, Long> counts = new HashMap<>(
                productRepository.countByStatus(sellerIds)
        );
        long total = counts.values().stream().mapToLong(Long::longValue).sum();
        counts.put("total", total);
        return counts;
    }

    // 상세 조회 - 판매자용
    @Transactional(readOnly = true)
    @PreAuthorize("hasAnyAuthority('SELLER', 'FULL_RIGHT')")
    public ProductDto getProductDetail(Long productId, Long sellerId) {
        Product product = findMyProduct(productId, sellerId);
        List<GroupedHistoryDto> histories = productHistoryService.getHistories(product);
        List<FileUpload> files = fileUploadRepository
                .findByDomainTypeAndDomainIdInAndIsDeletedFalseOrderBySortNoAsc("product", List.of(productId));
        return productMapper.toDto(product,
                productMapper.parseTiers(product.getQuantityPriceTier()),
                productMapper.toOptionGroupDtos(
                        optionGroupRepository.findByProductIdWithValues(product.getId())
                ),
                productMapper.toOptionDtos(
                        productOptionRepository.findByProductId(product.getId())
                ),
                histories,
                files);
    }

    // 상세 조회 - 관리자용
    @Transactional(readOnly = true)
    @PreAuthorize("hasAnyAuthority('ADMIN')")
    public ProductDto getAdminProductDetail(Long productId) {
        Product product = productRepository.findByIdAndIsDeletedFalse(productId)
                .orElseThrow(() -> new ProductNotFoundException("상품을 찾을 수 없습니다."));
        List<GroupedHistoryDto> histories = productHistoryService.getHistories(product);
        List<FileUpload> files = fileUploadRepository
                .findByDomainTypeAndDomainIdInAndIsDeletedFalseOrderBySortNoAsc("product", List.of(productId));
        return productMapper.toDto(product,
                productMapper.parseTiers(product.getQuantityPriceTier()),
                productMapper.toOptionGroupDtos(
                        optionGroupRepository.findByProductIdWithValues(product.getId())
                ),
                productMapper.toOptionDtos(
                        productOptionRepository.findByProductId(product.getId())
                ),
                histories,
                files);
    }

    // 상품 등록 - 판매자
    @Transactional
    @PreAuthorize("hasAnyAuthority('SELLER', 'FULL_RIGHT')")
    public void createProduct(Long sellerId,
                              ProductForm dto,
                              List<MultipartFile> mainImgs,
                              List<MultipartFile> detailImgs,
                              List<MultipartFile> productFiles) {
        List<String> savedPaths = new ArrayList<>();
        try {
            productValidationService.validate(dto, null);

            Member seller = memberRepository.findById(sellerId)
                    .orElseThrow(() -> new ProductNotFoundException("판매자를 찾을 수 없습니다."));

            Category category = categoryRepository.findById(dto.getCategoryId())
                    .orElseThrow(() -> new ProductNotFoundException("카테고리를 찾을 수 없습니다."));

            List<String> mainImgPaths = saveRequiredFiles(mainImgs, "product", "main", savedPaths);
            List<String> detailImgPaths = saveOptionalFiles(detailImgs, "product", "detail", savedPaths);
            List<String> productFilePaths = saveOptionalFiles(productFiles, "product", "file", savedPaths);

            Product product = Product.builder()
                    .member(seller)
                    .category(category)
                    .name(dto.getName())
                    .displayName(dto.getDisplayName())
                    .price(dto.getPrice())
                    .tag(dto.getTag())
                    .isAd(Boolean.TRUE.equals(dto.getIsAd()))
                    .level(dto.getLevel() != null ? dto.getLevel() : 0)
                    .moq(dto.getMoq() != null ? dto.getMoq() : 1)
                    .nation(dto.getNation() != null ? dto.getNation() : "K")
                    .isOption(Boolean.TRUE.equals(dto.getIsOption()))
                    .quantityPriceTier(productMapper.serializeTiers(dto.getQuantityPriceTiers()))
                    .build();


            productRepository.save(product);




            fileService.saveFilesToDb(filterValid(mainImgs), mainImgPaths, "product", product.getId(), "main");
            if (!detailImgPaths.isEmpty()) {
                fileService.saveFilesToDb(filterValid(detailImgs), detailImgPaths, "product", product.getId(), "detail");
            }
            if (!productFilePaths.isEmpty()) {
                fileService.saveFilesToDb(filterValid(productFiles), productFilePaths, "product", product.getId(), "file");
            }

            if (Boolean.TRUE.equals(dto.getIsOption())) {
                // option_group + option_value 저장
                // product_option 조합 자동 생성 (카테시안 곱, 견적 팀원 활용)
                saveOptionGroups(product, dto.getOptionGroups());
            }

            product.setMainImg(mainImgPaths.get(0).replaceFirst("^/upload/", ""));

            // 상품 등록 알람 - 관리자 전체
            notifyAllAdmins(
                    seller.getEmail(),
                    "PRODUCT",
                    "상품 승인 요청",
                    seller.getName() + " 판매자가 '" + dto.getName() + "' 상품을 등록했습니다.",
                    "/admin/products/" + product.getId()
            );

        } catch (ProductException | ProductNotFoundException | AccessDeniedException e) {
            if (!savedPaths.isEmpty()) fileService.deleteFiles(savedPaths);
            throw e;
        } catch (Exception e) {
            log.error("상품 등록 실패: {}", e.getMessage());
            if (!savedPaths.isEmpty()) fileService.deleteFiles(savedPaths);
            throw new ProductException("상품 등록에 실패했습니다.");
        }
    }

    // 상품 수정 - 판매자
    @Transactional
    @PreAuthorize("hasAnyAuthority('SELLER', 'FULL_RIGHT')")
    public void updateProduct(Long productId,
                              Long sellerId,
                              ProductForm dto,
                              List<MultipartFile> mainImgs,
                              List<MultipartFile> detailImgs,
                              List<MultipartFile> productFiles,
                              List<Long> deleteFileIds) {
        List<String> savedPaths = new ArrayList<>();
        try {
            productValidationService.validate(dto, productId);

            Product product = findMyProduct(productId, sellerId);

            String changedBy = getCurrentChangedBy();

            fileService.deleteFilesByIds(deleteFileIds);

            productHistoryService.saveChanges(product, dto, changedBy);

            Category category = categoryRepository.findById(dto.getCategoryId())
                    .orElseThrow(() -> new ProductNotFoundException("카테고리를 찾을 수 없습니다."));

            // role별 파일명 목록으로 그룹핑
            Map<String, String> beforeFileNames = fileUploadRepository
                    .findByDomainTypeAndDomainIdAndIsDeletedFalse("product", product.getId())
                    .stream()
                    .collect(Collectors.groupingBy(
                            FileUpload::getFileRole,
                            Collectors.mapping(FileUpload::getOriginalName, Collectors.joining(", "))
                    ));

            // 메인 이미지
            if (hasFiles(mainImgs)) {
                List<String> mainImgPaths = saveRequiredFiles(mainImgs, "product", "main", savedPaths);
                log.info("mainImageChange: {}", mainImgPaths);
                String afterNames = mainImgs.stream()
                        .filter(f -> f != null && !f.isEmpty())
                        .map(MultipartFile::getOriginalFilename)
                        .collect(Collectors.joining(", "));
                productHistoryService.save(product, "메인 이미지",
                        beforeFileNames.get("main"),
                        afterNames,
                        changedBy, null);
                fileService.saveFilesToDb(filterValid(mainImgs), mainImgPaths, "product", product.getId(), "main");
                product.setMainImg(mainImgPaths.get(0).replaceFirst("^/upload/", ""));
            }

            // 상세 이미지
            if (hasFiles(detailImgs)) {
                List<String> detailImgPaths = saveOptionalFiles(detailImgs, "product", "detail", savedPaths);
                String afterNames = detailImgs.stream()
                        .filter(f -> f != null && !f.isEmpty())
                        .map(MultipartFile::getOriginalFilename)
                        .collect(Collectors.joining(", "));
                productHistoryService.save(product, "상세 이미지",
                        beforeFileNames.get("detail"),
                        afterNames,
                        changedBy, null);
                fileService.saveFilesToDb(filterValid(detailImgs), detailImgPaths, "product", product.getId(), "detail");
            }

            // 상품 파일
            if (hasFiles(productFiles)) {
                List<String> productFilePaths = saveOptionalFiles(productFiles, "product", "file", savedPaths);
                String afterNames = productFiles.stream()
                        .filter(f -> f != null && !f.isEmpty())
                        .map(MultipartFile::getOriginalFilename)
                        .collect(Collectors.joining(", "));
                productHistoryService.save(product, "상품 파일",
                        beforeFileNames.get("file"),
                        afterNames,
                        changedBy, null);
                fileService.saveFilesToDb(filterValid(productFiles), productFilePaths, "product", product.getId(), "file");
            }

            product.setName(dto.getName());
            product.setDisplayName(dto.getDisplayName());
            product.setPrice(dto.getPrice());
            product.setCategory(category);
            product.setTag(dto.getTag());
            product.setMoq(dto.getMoq() != null ? dto.getMoq() : product.getMoq());
            product.setNation(dto.getNation() != null ? dto.getNation() : product.getNation());
            product.setIsOption(Boolean.TRUE.equals(dto.getIsOption()));
            product.setIsAd(Boolean.TRUE.equals(dto.getIsAd()));
            product.setLevel(dto.getLevel() != null ? dto.getLevel() : 0);
            product.setQuantityPriceTier(productMapper.serializeTiers(dto.getQuantityPriceTiers()));
            product.setProductStatus(ProductStatus.PENDING);

            // 수정 → 재승인 요청 알림
            notifyAllAdmins(
                    product.getMember().getEmail(),
                    "PRODUCT",
                    "상품 재승인 요청",
                    product.getMember().getName() + " 판매자가 '" + dto.getDisplayName() + "' 상품을 수정했습니다.",
                    "/admin/products/" + product.getId()
            );



            // 기존 그룹 + 조합 전체 삭제 후 재저장
            optionValueRepository.deleteByProductId(product.getId());
            optionGroupRepository.deleteByProductId(product.getId());
            productOptionRepository.deleteByProductId(product.getId());

            if (Boolean.TRUE.equals(dto.getIsOption())) {
                saveOptionGroups(product, dto.getOptionGroups());
            }

        } catch (ProductException | ProductNotFoundException e) {
            if (!savedPaths.isEmpty()) fileService.deleteFiles(savedPaths);
            throw e;
        } catch (Exception e) {
            log.error("상품 수정 실패: {}", e.getMessage());
            if (!savedPaths.isEmpty()) fileService.deleteFiles(savedPaths);
            throw new ProductException("상품 수정에 실패했습니다.");
        }
    }

    // 옵션 조합 활성화/비활성화 - 판매자
    @Transactional
    @PreAuthorize("hasAnyAuthority('SELLER', 'FULL_RIGHT')")
    public void updateOptionAvailability(Long productId, Long sellerId,
                                         Long optionId, Boolean isAvailable) {
        findMyProduct(productId, sellerId);
        ProductOption option = productOptionRepository.findById(optionId)
                .orElseThrow(() -> new ProductNotFoundException("옵션을 찾을 수 없습니다."));
        if (!option.getProduct().getId().equals(productId)) {
            throw new AccessDeniedException("해당 옵션에 접근할 수 없습니다.");
        }
        if (isAvailable) option.enable();
        else option.disable();
    }

    // OptionValue 활성화/비활성화
    @Transactional
    @PreAuthorize("hasAnyAuthority('SELLER', 'FULL_RIGHT')")
    public void updateOptionValueAvailability(Long productId, Long sellerId,
                                              Long valueId, Boolean isAvailable) {
        findMyProduct(productId, sellerId);
        OptionValue value = optionValueRepository.findById(valueId)
                .orElseThrow(() -> new ProductNotFoundException("옵션 값을 찾을 수 없습니다."));
        if (isAvailable) value.enable();
        else value.disable();
    }

    // OptionGroup 활성화/비활성화
    @Transactional
    @PreAuthorize("hasAnyAuthority('SELLER', 'FULL_RIGHT')")
    public void updateOptionGroupAvailability(Long productId, Long sellerId,
                                              Long groupId, Boolean isAvailable) {
        findMyProduct(productId, sellerId);
        OptionGroup group = optionGroupRepository.findById(groupId)
                .orElseThrow(() -> new ProductNotFoundException("옵션 그룹을 찾을 수 없습니다."));
        if (isAvailable) group.enable();
        else group.disable();

        // 하위 값들도 같이 처리
        group.getValues().forEach(v -> {
            if (isAvailable) v.enable();
            else v.disable();
        });
    }

    // 상품 승인 - 관리자
    @Transactional
    @PreAuthorize("hasAnyAuthority('ADMIN')")
    public void approveProduct(Long productId) {
        Product product = productRepository.findByIdAndIsDeletedFalse(productId)
                .orElseThrow(() -> new ProductNotFoundException("상품을 찾을 수 없습니다."));
        if (product.getProductStatus() != ProductStatus.PENDING) {
            throw new ProductException("승인 대기 상태의 상품만 승인할 수 있습니다.");
        }
        productHistoryService.saveStatusChange(product, product.getProductStatus(), ProductStatus.SALE, getCurrentChangedBy(), null);
        product.setProductStatus(ProductStatus.SALE);
        product.setRejectReason(null);

        // 판매자에게 승인 알림
        notificationService.notifyUser(
                buildNotice("ADMIN", product.getMember().getEmail(),
                        "PRODUCT", "상품 승인",
                        "'" + product.getDisplayName() + "' 상품이 승인되어 판매를 시작할 수 있습니다.",
                        "/mypage/products/" + product.getId())
        );



    }

    // 상품 반려 - 관리자
    @Transactional
    @PreAuthorize("hasAnyAuthority('ADMIN')")
    public void rejectProduct(Long productId, String reason) {
        Product product = productRepository.findByIdAndIsDeletedFalse(productId)
                .orElseThrow(() -> new ProductNotFoundException("상품을 찾을 수 없습니다."));
        if (product.getProductStatus() != ProductStatus.PENDING) {
            throw new ProductException("승인 대기 상태의 상품만 반려할 수 있습니다.");
        }
        productHistoryService.saveStatusChange(product, product.getProductStatus(), ProductStatus.REJECTED, getCurrentChangedBy(), reason);
        product.setProductStatus(ProductStatus.REJECTED);
        product.setRejectReason(reason);

        // 판매자에게 반려 알림
        notificationService.notifyUser(
                buildNotice("ADMIN", product.getMember().getEmail(),
                        "PRODUCT", "상품 반려",
                        "'" + product.getDisplayName() + "' 상품이 반려되었습니다. 사유: " + reason,
                        "/mypage/products/" + product.getId())
        );
    }

    // 판매 중지 - 판매자
    @Transactional
    @PreAuthorize("hasAnyAuthority('SELLER', 'FULL_RIGHT')")
    public void suspendProduct(Long productId, Long sellerId, String reason) {
        Product product = findMyProduct(productId, sellerId);
        if (product.getProductStatus() != ProductStatus.SALE) {
            throw new ProductException("판매중인 상품만 중지할 수 있습니다.");
        }
        productHistoryService.saveStatusChange(product, product.getProductStatus(), ProductStatus.SUSPENDED, getCurrentChangedBy(), reason);
        product.setProductStatus(ProductStatus.SUSPENDED);
        product.setRejectReason(reason);
    }

    // 재판매 신청 - 판매자
    @Transactional
    @PreAuthorize("hasAnyAuthority('SELLER', 'FULL_RIGHT')")
    public void resumeProduct(Long productId, Long sellerId) {
        Product product = findMyProduct(productId, sellerId);
        if (product.getProductStatus() != ProductStatus.SUSPENDED) {
            throw new ProductException("판매자가 중지한 상품만 재판매 신청할 수 있습니다.");
        }
        productHistoryService.saveStatusChange(product, product.getProductStatus(), ProductStatus.PENDING, getCurrentChangedBy(), null);
        product.setProductStatus(ProductStatus.PENDING);
        product.setRejectReason(null);

        notifyAllAdmins(
                product.getMember().getEmail(),
                "PRODUCT",
                "재판매 승인 요청",
                product.getMember().getName() + " 판매자가 '" + product.getDisplayName() + "' 상품 재판매를 신청했습니다.",
                "/admin/products/" + product.getId()
        );

    }

    // 상품 삭제 - 판매자
    @Transactional
    @PreAuthorize("hasAnyAuthority('SELLER', 'FULL_RIGHT')")
    public void deleteProduct(Long productId, Long sellerId, String reason) {
        Product product = findMyProduct(productId, sellerId);
        if (product.getProductStatus() != ProductStatus.SUSPENDED) {
            throw new ProductException("판매 중지 상태인 상품만 삭제할 수 있습니다.");
        }
        boolean hasPendingEstimate = estimateRepository
                .existsByProduct_IdAndEstimateStatusIn(productId,
                        List.of(EstimateStatus.REQUESTED, EstimateStatus.PROPOSED));
        if (hasPendingEstimate) {
            throw new ProductException("진행중인 견적서가 있어 삭제할 수 없습니다.");
        }
        productHistoryService.saveStatusChange(product, product.getProductStatus(), ProductStatus.DELETED, getCurrentChangedBy(), reason);
        product.setIsDeleted(true);
        product.setProductStatus(ProductStatus.DELETED);
        product.setRejectReason(reason);
    }

    // 판매 중지 - 관리자
    @Transactional
    @PreAuthorize("hasAnyAuthority('ADMIN')")
    public void forceSuspendProduct(Long productId, String reason) {
        Product product = productRepository.findByIdAndIsDeletedFalse(productId)
                .orElseThrow(() -> new ProductNotFoundException("상품을 찾을 수 없습니다."));
        productHistoryService.saveStatusChange(product, product.getProductStatus(), ProductStatus.FORCE_SUSPENDED, getCurrentChangedBy(), reason);
        product.setProductStatus(ProductStatus.FORCE_SUSPENDED);
        product.setRejectReason(reason);

        // 판매자에게 강제 중지 알림
        notificationService.notifyUser(
                buildNotice("ADMIN", product.getMember().getEmail(),
                        "PRODUCT", "상품 판매 강제 중지",
                        "'" + product.getDisplayName() + "' 상품이 관리자에 의해 판매 중지되었습니다. 사유: " + reason,
                        "/mypage/products/" + product.getId())
        );

        List<Estimate> pendingEstimates = estimateRepository
                .findByProduct_IdAndEstimateStatusIn(productId,
                        List.of(EstimateStatus.REQUESTED, EstimateStatus.PROPOSED));
        pendingEstimates.forEach(e -> {
            e.setEstimateStatus(EstimateStatus.REJECTED);
            e.setDescription("상품 강제 중지로 인한 자동 반려: " + reason);

            // 견적서 작성자에게 알람...

        });
    }

    // 재판매 처리 - 관리자
    @Transactional
    @PreAuthorize("hasAnyAuthority('ADMIN')")
    public void forceResumeProduct(Long productId) {
        Product product = productRepository.findByIdAndIsDeletedFalse(productId)
                .orElseThrow(() -> new ProductNotFoundException("상품을 찾을 수 없습니다."));
        if (product.getProductStatus() != ProductStatus.FORCE_SUSPENDED) {
            throw new ProductException("강제 중지된 상품만 해제할 수 있습니다.");
        }
        productHistoryService.saveStatusChange(product, product.getProductStatus(), ProductStatus.SALE, getCurrentChangedBy(), null);
        product.setProductStatus(ProductStatus.SALE);
        product.setRejectReason(null);


        notificationService.notifyUser(
                buildNotice("ADMIN", product.getMember().getEmail(),
                        "PRODUCT", "재판매 허용",
                        "'" + product.getDisplayName() + "' 상품이 관리자에 의해 재판매 허용되어 판매가 재개됩니다.",
                        "/mypage/products/" + product.getId())
        );
    }

    // 상품 삭제 - 관리자
    @Transactional
    @PreAuthorize("hasAnyAuthority('ADMIN')")
    public void forceDeleteProduct(Long productId, String reason) {
        Product product = productRepository.findByIdAndIsDeletedFalse(productId)
                .orElseThrow(() -> new ProductNotFoundException("상품을 찾을 수 없습니다."));
        if (product.getProductStatus() != ProductStatus.SUSPENDED
                && product.getProductStatus() != ProductStatus.FORCE_SUSPENDED) {
            throw new ProductException("판매 중지 또는 강제 중지 상태인 상품만 삭제할 수 있습니다.");
        }
        boolean hasPendingEstimate = estimateRepository
                .existsByProduct_IdAndEstimateStatusIn(productId,
                        List.of(EstimateStatus.REQUESTED, EstimateStatus.PROPOSED));
        if (hasPendingEstimate) {
            throw new ProductException("진행중인 견적서가 있어 삭제할 수 없습니다.");
        }
        productHistoryService.saveStatusChange(product, product.getProductStatus(), ProductStatus.DELETED, getCurrentChangedBy(), reason);
        product.setIsDeleted(true);
        product.setProductStatus(ProductStatus.DELETED);
        product.setRejectReason(reason);

        // 판매자에게 삭제 통보
        notificationService.notifyUser(
                buildNotice("ADMIN", product.getMember().getEmail(),
                        "PRODUCT", "상품 삭제",
                        "'" + product.getDisplayName() + "' 상품이 관리자에 의해 삭제되었습니다. 사유: " + reason,
                        "/mypage/products/" + product.getId())
        );
    }


    /**
     * 3일 이상 승인 대기 중인 상품 건수를 관리자 전체에게 요약 알림.
     * ServiceScheduler에서 매일 호출.
     */
    @Transactional(readOnly = true)
    public void notifyStalePendingApprovals() {
        LocalDateTime threshold = LocalDateTime.now().minusDays(3);
        long count = productRepository.countStalePending(ProductStatus.PENDING, threshold);

        if (count == 0) {
            log.info("3일 이상 승인 대기 상품 없음");
            return;
        }

        notifyAllAdmins(
                "SYSTEM",
                "PRODUCT",
                "승인 대기 상품 확인 요망",
                "3일 이상 승인 대기 중인 상품이 " + count + "건 있습니다. 확인이 필요합니다.",
                "/admin/products?productStatus=PENDING&page=0&size=20"
        );
    }

    // ────────────────────────────────────────────────────────────
    // private 헬퍼
    // ────────────────────────────────────────────────────────────

    private Product findMyProduct(Long productId, Long sellerId) {
        List<Long> sellerIds = resolveSellerIds(sellerId);
        return productRepository.findByIdAndMember_IdInAndIsDeletedFalse(productId, sellerIds)
                .orElseThrow(() -> new AccessDeniedException("해당 상품에 접근할 수 없습니다."));
    }

    private <T> void attachMainImg(List<T> products,
                                   Function<T, Long> idExtractor,
                                   BiConsumer<T, String> imgSetter) {
        List<Long> ids = products.stream()
                .map(idExtractor)
                .toList();

        Map<Long, FileUpload> fileMap = fileUploadRepository
                .findByDomainTypeAndDomainIdInAndFileRoleAndIsDeletedFalseOrderBySortNoAsc(
                        "product", ids, "main")
                .stream()
                .collect(Collectors.toMap(
                        FileUpload::getDomainId,
                        f -> f,
                        (a, b) -> a
                ));

        products.forEach(p -> {
            String mainImgPath = Optional.ofNullable(fileMap.get(idExtractor.apply(p)))
                    .map(FileUpload::getFilePath)
                    .orElse(null);
            imgSetter.accept(p, mainImgPath);
        });
    }

    private List<String> saveRequiredFiles(List<MultipartFile> files, String domainType,
                                           String fileRole, List<String> savedPaths) {
        List<MultipartFile> valid = filterValid(files);
        if (valid.isEmpty()) throw new RuntimeException("필수 파일이 없습니다: " + domainType);
        List<String> paths = fileService.saveFiles(valid, domainType, fileRole);
        if (paths == null || paths.isEmpty()) throw new RuntimeException("파일 저장 실패: " + domainType);
        savedPaths.addAll(paths);

        return paths.stream().map(this::toUrlPath).toList();
    }

    private List<String> saveOptionalFiles(List<MultipartFile> files, String domainType,
                                           String fileRole, List<String> savedPaths) {
        if (!hasFiles(files)) return List.of();
        return saveRequiredFiles(files, domainType, fileRole, savedPaths);
    }

    private List<MultipartFile> filterValid(List<MultipartFile> files) {
        if (files == null) return List.of();
        return files.stream().filter(f -> f != null && !f.isEmpty()).toList();
    }

    private boolean hasFiles(List<MultipartFile> files) {
        return files != null && files.stream().anyMatch(f -> f != null && !f.isEmpty());
    }

    private String toUrlPath(String absolutePath) {
        String normalized = absolutePath.replace("\\", "/");
        int idx = normalized.indexOf("upload/");
        if (idx == -1) {
            log.warn("upload/ 경로를 찾을 수 없음: {}", absolutePath);
            return normalized;
        }
        return "/" + normalized.substring(idx);
    }

    /**
     * 옵션 그룹 + 값 저장 후 product_option 조합 자동 생성 (카테시안 곱)
     * <p>
     * option_value.add_price  : 값별 추가금 (RED=1000, S=500 등)
     * product_option.add_price: 조합별 추가금 합산 (RED+S = 1500)
     * → 견적 계산 시 product_option.add_price 사용 권장
     */
    private void saveOptionGroups(Product product, List<OptionGroupDto> groupDtos) {
        if (groupDtos == null || groupDtos.isEmpty()) return;

        // 1. option_group + option_value 저장 -> 순서 보장 수정
        List<OptionGroup> savedGroups = groupDtos.stream()
                .sorted(Comparator.comparing(g -> g.getSortNo() != null ? g.getSortNo() : 0))
                .map(g -> {
                    OptionGroup group = OptionGroup.builder()
                            .product(product)
                            .groupName(g.getGroupName())
                            .isAvailable(g.getIsAvailable() != null ? g.getIsAvailable() : true)
                            .sortNo(g.getSortNo() != null ? g.getSortNo() : 0)
                            .build();

                    List<OptionValue> values = g.getValues().stream()
                            .sorted(Comparator.comparing(v -> v.getSortNo() != null ? v.getSortNo() : 0))
                            .map(v -> OptionValue.builder()
                                    .optionGroup(group)
                                    .value(v.getValue())
                                    .addPrice(v.getAddPrice() != null ? v.getAddPrice() : 0)
                                    .isAvailable(v.getIsAvailable() != null ? v.getIsAvailable() : true)
                                    .sortNo(v.getSortNo() != null ? v.getSortNo() : 0)
                                    .build())
                            .toList();

                    group.getValues().addAll(values);
                    return group;
                })
                .toList();
        optionGroupRepository.saveAll(savedGroups);

        // 2. option_value id → addPrice 맵
        Map<Long, Integer> valuePriceMap = savedGroups.stream()
                .flatMap(g -> g.getValues().stream())
                .collect(Collectors.toMap(
                        OptionValue::getId,
                        OptionValue::getAddPrice
                ));

        // 3. 카테시안 곱으로 조합 생성
        List<List<Long>> combinations = cartesian(
                savedGroups.stream()
                        .map(g -> g.getValues().stream()
                                .map(OptionValue::getId)
                                .toList())
                        .toList()
        );

        // 4. 조합별 addPrice = 포함된 값들의 addPrice 합산
        List<ProductOption> options = combinations.stream()
                .map(ids -> {
                    int totalAddPrice = ids.stream()
                            .mapToInt(id -> valuePriceMap.getOrDefault(id, 0))
                            .sum();
                    return ProductOption.builder()
                            .product(product)
                            .optionValueIds(ids)
                            .addPrice(totalAddPrice)
                            .isAvailable(true)
                            .build();
                })
                .toList();
        productOptionRepository.saveAll(options);
    }

    /**
     * 카테시안 곱 계산
     * 예) [[1,2], [3,4]] → [[1,3], [1,4], [2,3], [2,4]]
     */
    private List<List<Long>> cartesian(List<List<Long>> lists) {
        List<List<Long>> result = new ArrayList<>();
        result.add(new ArrayList<>());

        for (List<Long> ids : lists) {
            List<List<Long>> newResult = new ArrayList<>();
            for (List<Long> existing : result) {
                for (Long id : ids) {
                    List<Long> newCombo = new ArrayList<>(existing);
                    newCombo.add(id);
                    newResult.add(newCombo);
                }
            }
            result = newResult;
        }
        return result;
    }

    private List<Long> resolveSellerIds(Long memberId) {
        Member member = memberRepository.findById(memberId)
                .orElseThrow(() -> new ProductNotFoundException("회원을 찾을 수 없습니다."));
        List<Long> sellerIds = new ArrayList<>();
        sellerIds.add(memberId);
        if (member.getParentsEmail() == null) {
            memberRepository.findByParentsEmail(member.getEmail())
                    .forEach(child -> sellerIds.add(child.getId()));
        }
        return sellerIds;
    }

    // 변경자 구분
    private String getCurrentChangedBy() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) return "알 수 없음";

        boolean isAdmin = auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ADMIN"));
        if (isAdmin) return "ADMIN";

        // 판매자 - 부모/자식 구분
        return memberRepository.findByEmail(auth.getName())
                .map(m -> m.getParentsEmail() != null ? "SELLER" : "PARENTS")
                .orElse("SELLER");
    }


    private ProductDetailOptionGroupDto mapToProductDetailOptionGroupDto(OptionGroup group) {
        return ProductDetailOptionGroupDto.builder()
                .groupId(group.getId())
                .groupName(group.getGroupName())
                .sortNo(group.getSortNo())
                .values(group.getValues().stream()
                        .filter(value -> Boolean.TRUE.equals(value.getIsAvailable()))
                        .sorted(Comparator.comparing(OptionValue::getSortNo)
                                .thenComparing(OptionValue::getId))
                        .map(this::mapToProductDetailOptionValueDto)
                        .toList())
                .build();
    }

    private ProductDetailOptionValueDto mapToProductDetailOptionValueDto(OptionValue value) {
        return ProductDetailOptionValueDto.builder()
                .valueId(value.getId())
                .value(value.getValue())
                .addPrice(value.getAddPrice())
                .sortNo(value.getSortNo())
                .build();
    }

    private ProductDetailOptionCombinationDto mapToProductDetailOptionCombinationDto(
            ProductOption option, Integer basePrice, Integer discountRate) {

        List<Long> optionValueIds = option.getOptionValueIds() != null
                ? option.getOptionValueIds()
                : List.of();

        int addPrice = option.getAddPrice() != null ? option.getAddPrice() : 0;

        int discountedBase = (int) Math.round(basePrice * (1 - discountRate / 100.0));
        int salePrice = discountedBase + addPrice;

        return ProductDetailOptionCombinationDto.builder()
                .combinationId(option.getId())
                .optionValueIds(optionValueIds)
                .addPrice(addPrice)
                .salePrice(salePrice)
                .available(Boolean.TRUE.equals(option.getIsAvailable()))
                .build();
    }

    // 알람 빌더 헬퍼
    private NotificationResponseDto buildNotice(String writerEmail,
                                                String targetEmail,
                                                String type,
                                                String title,
                                                String content,
                                                String linkUrl) {
        return NotificationResponseDto.builder()
                .targetEmail(targetEmail)
                .type(type)
                .title(title)
                .content(content)
                .linkUrl(linkUrl)
                .scope("PRIVATE")
                .important(false)
                .build();
    }

    private void notifyAllAdmins(String writerEmail,
                                 String type,
                                 String title,
                                 String content,
                                 String linkUrl) {
        memberRepository.findAllAdmins()
                .forEach(admin -> notificationService.notifyUser(
                        buildNotice(writerEmail, admin.getEmail(), type, title, content, linkUrl)
                ));
    }



    private ProductListDto mapToProductListDto(Product p, Set<Long> wishedIds, Integer discountRate) {
        return ProductListDto.builder()
                .id(p.getId())
                .name(p.getDisplayName())
                .price(p.getPrice())
                .categoryCode(p.getCategory().getCategoryCode())
                .categoryName(p.getCategory().getCategoryName())
                .mainImg(p.getMainImg())
                .discountRate(discountRate)
                .finalPrice((int) Math.round(p.getPrice() * (1 - discountRate / 100.0)))
                .wished(wishedIds.contains(p.getId()))
                .build();


    }

}

