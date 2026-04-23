package com.goodee.b2b.product;

import com.goodee.b2b.category.QCategory;
import com.goodee.b2b.product.dto.ProductSearchDto;
import com.goodee.b2b.product.entity.QProduct;
import com.querydsl.core.BooleanBuilder;
import com.querydsl.core.types.OrderSpecifier;

public class ProductQueryBuilder {

    // 조건 필터링
    public static BooleanBuilder createFilterBuilder(
            ProductSearchDto searchDto,
            QProduct product,
            QCategory category) {

        BooleanBuilder builder = new BooleanBuilder();

        builder.and(category.isUse.isTrue());
        builder.and(product.isDeleted.isFalse());

        // 카테고리
        if (searchDto.getCategoryCode() != null && !searchDto.getCategoryCode().isBlank()) {
            String code = searchDto.getCategoryCode();

            // 소분류 추가 확장성을 고려해서 중분류도 Like로 하기.
            if (code.length() == 2 || code.length() == 4) {
                builder.and(category.categoryCode.startsWith(code));
            } else {
                builder.and(category.categoryCode.eq(code));
            }
        }

        // 키워드
        if (searchDto.getKeyword() != null && !searchDto.getKeyword().isBlank()) {
            String pattern = "%" + searchDto.getKeyword() + "%";
            // 타입이 null일때 전체로 주입
            String type = searchDto.getKeywordType() == null ? "ALL" : searchDto.getKeywordType();

            // TAG 확장성 고려
            switch (type) {
                case "NAME" -> builder.and(product.name.like(pattern));
                case "TAG"  -> builder.and(product.tag.like(pattern));
                default     -> builder.and(
                        product.name.like(pattern)
                                .or(product.tag.like(pattern))
                );
            }
        }

        // 최소 가격
        if (searchDto.getPriceMin() != null) {
            builder.and(product.price.goe(searchDto.getPriceMin()));
        }

        // 최대 가격
        if (searchDto.getPriceMax() != null) {
            builder.and(product.price.loe(searchDto.getPriceMax()));
        }

        // 최소 수량
        if (searchDto.getMoq()!= null) {
            builder.and(product.moq.loe(searchDto.getMoq()));
        }

        // 수입상품 체크 시 nation != KR
        if (searchDto.getNation() != null && !searchDto.getNation().isBlank()) {
            builder.and(product.nation.isNotNull());
            builder.and(product.nation.ne("KR"));
        }
        return builder;
    }

    // 정렬 조건
    public static OrderSpecifier<?>[] getOrderSpecifier(ProductSearchDto searchDto, QProduct product) {
        if (searchDto.getSort() == null) {
            return new OrderSpecifier[]{
                    product.level.desc(),
                    product.created.desc()
            };
        }

        return switch (searchDto.getSort()) {
            // 낮은 가격 순
            case "price_asc"  -> new OrderSpecifier[]{product.price.asc()};
            // 높은 가격 순
            case "price_desc" -> new OrderSpecifier[]{product.price.desc()};
            // 최신순
            case "latest"    -> new OrderSpecifier[]{product.created.desc()};
            case "popular"   -> new OrderSpecifier[]{
                    product.salesCount.desc(),
                    product.created.desc()
            };
            // 추천순
            case "recommend" -> new OrderSpecifier[]{
                    product.level.desc(),
                    product.created.desc()
            };
            default -> new OrderSpecifier[]{
                    product.level.desc(),
                    product.created.desc()
            };
        };
    }



}
