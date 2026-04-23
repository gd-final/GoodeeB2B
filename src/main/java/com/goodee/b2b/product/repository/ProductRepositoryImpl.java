package com.goodee.b2b.product.repository;

import com.goodee.b2b.category.QCategory;
import com.goodee.b2b.member.QMember;
import com.goodee.b2b.product.ProductStatus;
import com.goodee.b2b.product.dto.*;
import com.goodee.b2b.product.ProductQueryBuilder;
import com.goodee.b2b.product.entity.QProduct;
import com.querydsl.core.BooleanBuilder;
import com.querydsl.core.types.OrderSpecifier;
import com.querydsl.core.types.Projections;
import com.querydsl.core.types.dsl.Expressions;
import com.querydsl.core.types.dsl.NumberExpression;
import com.querydsl.jpa.impl.JPAQueryFactory;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Repository
@RequiredArgsConstructor
public class ProductRepositoryImpl implements ProductRepositoryCustom {

    private final JPAQueryFactory queryFactory;
    private final QProduct product = QProduct.product;
    private final QCategory category = QCategory.category;
    private final QMember member = QMember.member;

    @Override
    public PageImpl<ProductListQueryDto> searchProducts(
            ProductSearchDto searchDto,
            Pageable pageable,
            Integer discountRate) {

        BooleanBuilder builder = ProductQueryBuilder
                .createFilterBuilder(searchDto, product, category)
                .and(product.productStatus.eq(ProductStatus.SALE));

        OrderSpecifier<?>[] orderSpecifiers = ProductQueryBuilder
                .getOrderSpecifier(searchDto, product);

        // 최종 가격기준 정렬할려고 DB 내에서 계산 처리
        int rate = discountRate != null ? discountRate : 0;
        NumberExpression<Integer> finalPrice = rate > 0
                ? product.price.subtract(product.price.multiply(rate).divide(100))
                : product.price;

        List<ProductListQueryDto> results = queryFactory
                .select(new QProductListQueryDto(  // Projections.constructor → QDto
                        product.id,
                        product.displayName.as("name"),
                        product.price,
                        category.categoryCode,
                        category.categoryName,
                        Expressions.constant(rate),
                        finalPrice,
                        product.mainImg
                ))
                .from(product)
                .join(product.category, category)
                .where(builder)
                .orderBy(orderSpecifiers)
                .offset(pageable.getOffset())
                .limit(pageable.getPageSize())
                .fetch();

        long total = Optional.ofNullable(queryFactory
                .select(product.count())
                .from(product)
                .join(product.category, category)
                .where(builder)
                .fetchOne()).orElse(0L);

        return new PageImpl<>(results, pageable, total);
    }

    @Override
    public Optional<ProductDto2> findProductById(Long productId) {
        ProductDto2 result = queryFactory
                .select(Projections.constructor(ProductDto2.class,
                        product.id,
                        product.displayName.as("name"),
                        product.tag,
                        category.id,
                        category.categoryName,
                        category.categoryCode,
                        member.id,
                        member.name,
                        product.price,
                        product.moq,
                        product.salesCount,
                        product.viewCount,
                        product.isOption,
                        product.isAd,
                        product.level,
                        product.nation,
                        product.quantityPriceTier,
                        product.created,
                        product.updated
                ))
                .from(product)
                .leftJoin(product.category, category)
                .leftJoin(product.member, member)
                .where(product.id.eq(productId)
                        .and(product.isDeleted.eq(false))
                        .and(product.productStatus.eq(ProductStatus.SALE))
                        .and(category.isUse.eq(true)))
                .fetchOne();

        return Optional.ofNullable(result);
    }

    @Override
    public List<ProductListDto> findSimilarAdProducts(Long productId, String categoryCode) {
        QProduct product = QProduct.product;
        QCategory category = QCategory.category;

        return queryFactory
                .select(Projections.bean(ProductListDto.class,
                        product.id,
                        product.displayName.as("name"),
                        product.price,
                        product.mainImg,
                        category.categoryCode.as("categoryCode"),
                        category.categoryName.as("categoryName")
                ))
                .from(product)
                .join(product.category, category)
                .where(
                        product.id.ne(productId),
                        product.isAd.eq(true),
                        product.isDeleted.eq(false),
                        product.productStatus.eq(ProductStatus.SALE),
                        category.isUse.eq(true),
                        category.categoryCode.eq(categoryCode)
                )
                .orderBy(
                        product.salesCount.desc(),
                        product.created.desc()
                )
                .limit(20)
                .fetch();
    }

    @Override
    public Page<ProductManagementListDto> searchMyProducts(List<Long> sellerIds,
                                                           ProductManagementSearchDto s,
                                                           Pageable pageable) {
        QProduct p = QProduct.product;
        QCategory c = QCategory.category;
        QMember member = QMember.member;

        BooleanBuilder where = new BooleanBuilder()
                .and(p.isDeleted.isFalse());

        if (sellerIds != null && !sellerIds.isEmpty())
            where.and(p.member.id.in(sellerIds));

        applyConditions(where, p, s);

        List<ProductManagementListDto> content = queryFactory
                .select(Projections.constructor(ProductManagementListDto.class,
                        p.id,
                        p.name,
                        p.displayName,
                        p.price,
                        p.productStatus,
                        c.categoryName,
                        p.member.name,
                        p.member.bizName,
                        p.created
                ))
                .from(p)
                .leftJoin(p.category, c)
                .leftJoin(p.member, member)
                .where(where)
                .orderBy(p.updated.coalesce(p.created).desc())
                .offset(pageable.getOffset())
                .limit(pageable.getPageSize())
                .fetch();

        Long total = queryFactory
                .select(p.count())
                .from(p)
                .leftJoin(p.category, c)
                .where(where)
                .fetchOne();

        return new PageImpl<>(content, pageable, total == null ? 0 : total);
    }

    private void applyConditions(BooleanBuilder where, QProduct p,
                                 ProductManagementSearchDto s) {
        if (StringUtils.hasText(s.getName()))
            where.and(p.name.containsIgnoreCase(s.getName()));
        if (s.getProductStatus() != null)
            where.and(p.productStatus.eq(s.getProductStatus()));
        if (s.getCategoryId() != null)
            where.and(p.category.id.eq(s.getCategoryId()));
        if (StringUtils.hasText(s.getCategoryName()))
            where.and(p.category.categoryName.containsIgnoreCase(s.getCategoryName()));
        if (s.getCreatedAtFrom() != null)
            where.and(p.created.goe(s.getCreatedAtFrom().atStartOfDay()));
        if (s.getCreatedAtTo() != null)
            where.and(p.created.loe(s.getCreatedAtTo().atTime(23, 59, 59)));
        if (StringUtils.hasText(s.getSellerName()))
            where.and(p.member.name.containsIgnoreCase(s.getSellerName()));
        if (StringUtils.hasText(s.getBizName()))
            where.and(p.member.bizName.containsIgnoreCase(s.getBizName()));
    }

    @Override
    public Map<String, Long> countByStatus(List<Long> sellerIds) {
        QProduct p = QProduct.product;

        BooleanBuilder where = new BooleanBuilder()
                .and(p.isDeleted.isFalse());

        if (sellerIds != null && !sellerIds.isEmpty())
            where.and(p.member.id.in(sellerIds));

        return queryFactory
                .select(p.productStatus, p.count())
                .from(p)
                .where(where)
                .groupBy(p.productStatus)
                .fetch()
                .stream()
                .collect(Collectors.toMap(
                        tuple -> tuple.get(p.productStatus).name(),
                        tuple -> tuple.get(p.count())
                ));
    }
}
