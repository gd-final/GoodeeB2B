package com.goodee.b2b.estimate;

import com.goodee.b2b.search.SearchKeywordNormalizer;
import com.querydsl.core.BooleanBuilder;
import com.querydsl.jpa.impl.JPAQueryFactory;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
@RequiredArgsConstructor
public class EstimateRepositoryImpl implements EstimateRepositoryCustom {

    private final JPAQueryFactory queryFactory;
    private final SearchKeywordNormalizer searchKeywordNormalizer;

    @Override
    public Page<Estimate> searchMyEstimates(String buyerEmail, EstimateSearchDto searchDto, Pageable pageable) {
        QEstimate estimate = QEstimate.estimate;

        BooleanBuilder builder = new BooleanBuilder();
        builder.and(estimate.buyer.email.eq(buyerEmail));

        if (searchDto.getStatus() != null) {
            builder.and(estimate.estimateStatus.eq(searchDto.getStatus()));
        }

        if (searchDto.getProductName() != null && !searchDto.getProductName().isBlank()) {
            String normalizedProductName = searchKeywordNormalizer.normalize(searchDto.getProductName());
            if (normalizedProductName != null) {
                builder.and(estimate.productName.contains(normalizedProductName));
            }
        }

        if (searchDto.getCreatedFrom() != null) {
            builder.and(estimate.createdAt.goe(searchDto.getCreatedFrom().atStartOfDay()));
        }

        if (searchDto.getCreatedTo() != null) {
            LocalDateTime end = searchDto.getCreatedTo().plusDays(1).atStartOfDay();
            builder.and(estimate.createdAt.lt(end));
        }

        List<Estimate> content = queryFactory
                .selectFrom(estimate)
                .where(builder)
                .orderBy(estimate.updatedAt.coalesce(estimate.createdAt).desc(),
                        estimate.createdAt.desc(),
                        estimate.estimateId.desc())
                .offset(pageable.getOffset())
                .limit(pageable.getPageSize())
                .fetch();

        Long total = queryFactory
                .select(estimate.count())
                .from(estimate)
                .where(builder)
                .fetchOne();

        return new PageImpl<>(content, pageable, total == null ? 0 : total);
    }

    @Override
    public Page<Estimate> searchSellerEstimates(String sellerEmail, Long productId, EstimateSearchDto searchDto, Pageable pageable) {
        QEstimate estimate = QEstimate.estimate;

        BooleanBuilder builder = new BooleanBuilder();
        builder.and(estimate.seller.email.eq(sellerEmail));

        if (productId != null) {
            builder.and(estimate.product.id.eq(productId));
        }

        if (searchDto.getStatus() != null) {
            builder.and(estimate.estimateStatus.eq(searchDto.getStatus()));
        }

        if (searchDto.getProductName() != null && !searchDto.getProductName().isBlank()) {
            String normalizedProductName = searchKeywordNormalizer.normalize(searchDto.getProductName());
            if (normalizedProductName != null) {
                builder.and(estimate.productName.contains(normalizedProductName));
            }
        }

        if (searchDto.getCreatedFrom() != null) {
            builder.and(estimate.createdAt.goe(searchDto.getCreatedFrom().atStartOfDay()));
        }

        if (searchDto.getCreatedTo() != null) {
            LocalDateTime end = searchDto.getCreatedTo().plusDays(1).atStartOfDay();
            builder.and(estimate.createdAt.lt(end));
        }

        List<Estimate> content = queryFactory
                .selectFrom(estimate)
                .where(builder)
                .orderBy(estimate.updatedAt.coalesce(estimate.createdAt).desc(),
                        estimate.createdAt.desc(),
                        estimate.estimateId.desc())
                .offset(pageable.getOffset())
                .limit(pageable.getPageSize())
                .fetch();

        Long total = queryFactory
                .select(estimate.count())
                .from(estimate)
                .where(builder)
                .fetchOne();

        return new PageImpl<>(content, pageable, total == null ? 0 : total);
    }
}
