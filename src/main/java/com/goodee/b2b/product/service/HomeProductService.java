package com.goodee.b2b.product.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.goodee.b2b.member.BuyerGradeRepository;
import com.goodee.b2b.member.Member;
import com.goodee.b2b.member.MemberRepository;
import com.goodee.b2b.product.dto.HomeProductListDto;
import com.goodee.b2b.product.dto.ProductListDto;
import com.goodee.b2b.product.entity.Product;
import com.goodee.b2b.product.repository.HomeProductRepository;
import com.goodee.b2b.wishlist.WishlistRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.data.domain.Pageable;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class HomeProductService {

    private static final String HOME_PRODUCT_CACHE_KEY = "product:home:ad";
    private static final List<String> HOME_CATEGORY_CODES = List.of("10", "20", "30", "40", "50");
    private static final String HOME_BEST_PRODUCT_CACHE_KEY = "product:home:best";
    private static final String HOME_MONTHLY_POPULAR_PRODUCT_CACHE_KEY = "product:home:popular:monthly";

    private final HomeProductRepository homeProductRepository;
    private final BuyerGradeRepository buyerGradeRepository;
    private final MemberRepository memberRepository;
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;
    private final WishlistRepository wishlistRepository;

    // 전달받은 페이지 조건으로 전체 추천 상품 20개를 Redis 기본 키에 저장한다.
    public void refreshHomeProductCache(Pageable pageable) {
        List<Product> products = homeProductRepository.findHomeAdProducts(pageable);
        saveHomeProductCache(products, HOME_PRODUCT_CACHE_KEY);
    }

    // 베스트 100 Redis 키에 저장
    public void refreshHomeBestProductCache(Pageable pageable) {
        List<Product> products = homeProductRepository.findHomeBestProducts(pageable);
        saveHomeProductCache(products, HOME_BEST_PRODUCT_CACHE_KEY);
    }

    // 특정 카테고리 코드에 해당하는 추천 상품 20개를 카테고리 전용 Redis 키에 저장한다.
    public void refreshHomeProductCacheByCategoryCode(String categoryCode, Pageable pageable) {
        List<Product> products = homeProductRepository.findHomeAdProductsByCategoryCodeStartingWith(categoryCode, pageable);
        saveHomeProductCache(products, buildCategoryCacheKey(categoryCode));
    }

    // 카테고리 코드 목록을 반복문으로 돌면서 각 카테고리 캐시를 순차적으로 갱신한다.
    public void refreshCategoryHomeProductCaches(Pageable pageable) {
        for (String categoryCode : HOME_CATEGORY_CODES) {
            refreshHomeProductCacheByCategoryCode(categoryCode, pageable);
        }
    }
    // 최근 한달 인기 상품 Redis 키에 저장
    public void refreshHomeMonthlyPopularProductCache(Pageable pageable) {
        Timestamp startAt = Timestamp.valueOf(LocalDateTime.now().minusMonths(1));
        List<HomeProductListDto> products = homeProductRepository.findMonthlyPopularProducts(startAt, pageable);
        saveHomeProductDtoCache(products, HOME_MONTHLY_POPULAR_PRODUCT_CACHE_KEY);
    }

    // 메인 추천 상품 캐러셀에서 바로 사용할 전체 상품 캐시를 Redis에서 조회한다.
    public List<HomeProductListDto> getCachedHomeProducts() {
        return readHomeProductCache(HOME_PRODUCT_CACHE_KEY);
    }

    // 카테고리 버튼 클릭 시 사용할 카테고리별 상품 캐시를 Redis에서 조회한다.
    public List<HomeProductListDto> getCachedHomeProductsByCategoryCode(String categoryCode) {
        return readHomeProductCache(buildCategoryCacheKey(categoryCode));
    }

    // 베스트100 Redis에서 조회
    public List<HomeProductListDto> getCachedHomeBestProducts() {
        return readHomeProductCache(HOME_BEST_PRODUCT_CACHE_KEY).stream()
                .toList();
    }

    // 최근 인기 상품 Redis에서 조회
    public List<HomeProductListDto> getCachedHomeMonthlyPopularProducts() {
        return readHomeProductCache(HOME_MONTHLY_POPULAR_PRODUCT_CACHE_KEY);
    }

    private void saveHomeProductCache(List<Product> products, String cacheKey) {
        List<HomeProductListDto> homeProducts = products.stream()
                .map(product -> HomeProductListDto.builder()
                        .id(product.getId())
                        .displayName(product.getDisplayName())
                        .price(product.getPrice())
                        .mainImg(product.getMainImg())
                        .categoryCode(product.getCategory().getCategoryCode())
                        .categoryName(product.getCategory().getCategoryName())
                        .build())
                .toList();

        try {
            String json = objectMapper.writeValueAsString(homeProducts);
            redisTemplate.opsForValue().set(cacheKey, json);
        } catch (DataAccessException e) {
            log.warn("Redis unavailable. skip home product cache refresh. key={}", cacheKey, e);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("홈 상품 Redis 저장 실패", e);
        }
    }

    private void saveHomeProductDtoCache(List<HomeProductListDto> homeProducts, String cacheKey) {
        try {
            String json = objectMapper.writeValueAsString(homeProducts);
            redisTemplate.opsForValue().set(cacheKey, json);
        } catch (DataAccessException e) {
            log.warn("Redis unavailable. skip home product cache refresh. key={}", cacheKey, e);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("홈 상품 Redis 저장 실패", e);
        }
    }

    private List<HomeProductListDto> readHomeProductCache(String cacheKey) {
        try {
            return readHomeProductCacheFromRedis(cacheKey);
        } catch (DataAccessException e) {
            log.warn("Redis unavailable. fallback home product cache to empty list. key={}", cacheKey, e);
            return List.of();
        }
    }

    private List<HomeProductListDto> readHomeProductCacheFromRedis(String cacheKey) {
        String json = redisTemplate.opsForValue().get(cacheKey);

        if (json == null || json.isBlank()) {
            return List.of();
        }

        try {
            return objectMapper.readValue(
                    json,
                    new TypeReference<List<HomeProductListDto>>() {}
            );
        } catch (JsonProcessingException e) {
            throw new RuntimeException("홈 상품 Redis 조회 실패", e);
        }
    }
    private String buildCategoryCacheKey(String categoryCode) {
        return HOME_PRODUCT_CACHE_KEY + ":" + categoryCode;
    }

    @Transactional(readOnly = true)
    public Integer getHomeDiscountRate(Long memberId) {
        if (memberId == null) {
            return buyerGradeRepository.findByGradeName("VIP")
                    .map(buyerGrade -> buyerGrade.getBenefit())
                    .orElse(0);
        }

        Member member = memberRepository.findById(memberId)
                .orElseThrow(() -> new RuntimeException("회원 없음"));

        return member.getBuyerGrade() != null
                ? member.getBuyerGrade().getBenefit()
                : 0;
    }



    // 여기서부턴 개별 페이지

    // 추천상품 페이지에서 동기식 조회
    @Transactional(readOnly = true)
    public List<ProductListDto> getAdProductsForPage(Long memberId, Pageable pageable) {

        Integer discountRate = getHomeDiscountRate(memberId);
        List<Product> products = homeProductRepository.findHomeAdProducts(pageable);

        if (products.isEmpty()) {
            return List.of();
        }
        List<Long> productIds = products.stream()
                .map(Product::getId)
                .toList();

        Set<Long> wishedIds = memberId != null
                ? wishlistRepository.findWishedProductIdsByMember_IdAndProduct_IdIn(memberId, productIds)
                : Set.of();

        return products.stream()
                .map(product -> ProductListDto.builder()
                        .id(product.getId())
                        .name(product.getDisplayName())
                        .price(product.getPrice())
                        .categoryCode(product.getCategory().getCategoryCode())
                        .categoryName(product.getCategory().getCategoryName())
                        .mainImg(product.getMainImg())
                        .discountRate(discountRate)
                        .finalPrice((int) Math.round(product.getPrice() * (1 - discountRate / 100.0)))
                        .wished(wishedIds.contains(product.getId()))
                        .build())
                .toList();
    }

    // 카테고리별 상품조회
    @Transactional(readOnly = true)
    public List<ProductListDto> getAdProductsForPageByCategoryCode(Long memberId, String categoryCode, Pageable pageable) {
        Integer discountRate = getHomeDiscountRate(memberId);
        List<Product> products = homeProductRepository.findHomeAdProductsByCategoryCodeStartingWith(categoryCode, pageable);

        if (products.isEmpty()) {
            return List.of();
        }

        List<Long> productIds = products.stream()
                .map(Product::getId)
                .toList();

        Set<Long> wishedIds = memberId != null
                ? wishlistRepository.findWishedProductIdsByMember_IdAndProduct_IdIn(memberId, productIds)
                : Set.of();

        return products.stream()
                .map(product -> ProductListDto.builder()
                        .id(product.getId())
                        .name(product.getDisplayName())
                        .price(product.getPrice())
                        .categoryCode(product.getCategory().getCategoryCode())
                        .categoryName(product.getCategory().getCategoryName())
                        .mainImg(product.getMainImg())
                        .discountRate(discountRate)
                        .finalPrice((int) Math.round(product.getPrice() * (1 - discountRate / 100.0)))
                        .wished(wishedIds.contains(product.getId()))
                        .build())
                .toList();
    }

    // 최근 한달 인기순 상품 조회
    @Transactional(readOnly = true)
    public List<ProductListDto> getMonthlyPopularProductsForPage(Long memberId, Pageable pageable) {
        Integer discountRate = getHomeDiscountRate(memberId);
        Timestamp startAt = Timestamp.valueOf(LocalDateTime.now().minusMonths(1));
        List<HomeProductListDto> products = homeProductRepository.findMonthlyPopularProducts(startAt, pageable);

        if (products.isEmpty()) {
            return List.of();
        }

        List<Long> productIds = products.stream()
                .map(HomeProductListDto::getId)
                .toList();

        Set<Long> wishedIds = memberId != null
                ? wishlistRepository.findWishedProductIdsByMember_IdAndProduct_IdIn(memberId, productIds)
                : Set.of();

        return products.stream()
                .map(product -> ProductListDto.builder()
                        .id(product.getId())
                        .name(product.getDisplayName())
                        .price(product.getPrice())
                        .categoryCode(product.getCategoryCode())
                        .categoryName(product.getCategoryName())
                        .mainImg(product.getMainImg())
                        .discountRate(discountRate)
                        .finalPrice((int) Math.round(product.getPrice() * (1 - discountRate / 100.0)))
                        .wished(wishedIds.contains(product.getId()))
                        .build())
                .toList();
    }


    // 베스트100 상품 페이지에서 인기 상품 조회
    @Transactional(readOnly = true)
    public List<ProductListDto> getBestProductsForPage(Long memberId, Pageable pageable) {
        Integer discountRate = getHomeDiscountRate(memberId);
        List<Product> products = homeProductRepository.findHomeBestProducts(pageable);

        if (products.isEmpty()) {
            return List.of();
        }

        List<Long> productIds = products.stream()
                .map(Product::getId)
                .toList();

        Set<Long> wishedIds = memberId != null
                ? wishlistRepository.findWishedProductIdsByMember_IdAndProduct_IdIn(memberId, productIds)
                : Set.of();

        return products.stream()
                .map(product -> ProductListDto.builder()
                        .id(product.getId())
                        .name(product.getDisplayName())
                        .price(product.getPrice())
                        .categoryCode(product.getCategory().getCategoryCode())
                        .categoryName(product.getCategory().getCategoryName())
                        .mainImg(product.getMainImg())
                        .discountRate(discountRate)
                        .finalPrice((int) Math.round(product.getPrice() * (1 - discountRate / 100.0)))
                        .wished(wishedIds.contains(product.getId()))
                        .build())
                .toList();
    }
}
