package com.goodee.b2b.member;

import com.querydsl.core.BooleanBuilder;
import com.querydsl.core.types.Projections;
import com.querydsl.jpa.impl.JPAQuery;
import com.querydsl.jpa.impl.JPAQueryFactory;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;

import java.util.List;

@Repository
@RequiredArgsConstructor
public class DecideSellerAuthRepositoryImpl implements DecideSellerAuthRepositoryCustom {

    private final JPAQueryFactory queryFactory;

    @Override
    public Page<SellerApplicationListDto> findApplicationsWithFilters(
            Pageable pageable,
            String status,
            String searchKeyword,
            String category) {

        QDecideSellerAuth auth = QDecideSellerAuth.decideSellerAuth;
        QDecideSellerAuth subAuth = new QDecideSellerAuth("subAuth");
        QMember applier = new QMember("applier");

        // 사용자별 최신 신청 ID를 찾는 서브쿼리
        JPAQuery<Long> latestApplicationIds = queryFactory
                .select(subAuth.id.max())
                .from(subAuth)
                .groupBy(subAuth.applier.id);

        JPAQuery<SellerApplicationListDto> query = queryFactory
                .select(Projections.constructor(SellerApplicationListDto.class,
                        auth.id,
                        applier.name,
                        applier.bizName,
                        auth.saleCategory,
                        auth.createdAt,
                        auth.decided,
                        auth.approved
                ))
                .from(auth)
                .leftJoin(auth.applier, applier)
                .where(auth.id.in(latestApplicationIds));

        BooleanBuilder whereBuilder = new BooleanBuilder();

        // 상태 필터
        if (StringUtils.hasText(status) && !"ALL".equals(status)) {
            switch (status) {
                case "PENDING":
                    whereBuilder.and(auth.decided.eq(false));
                    break;
                case "APPROVED":
                    whereBuilder.and(auth.decided.eq(true).and(auth.approved.eq(true)));
                    break;
                case "REJECTED":
                    whereBuilder.and(auth.decided.eq(true).and(auth.approved.eq(false)));
                    break;
            }
        }

        // 검색 키워드 (신청자명 또는 회사명)
        if (StringUtils.hasText(searchKeyword)) {
            whereBuilder.and(
                    applier.name.containsIgnoreCase(searchKeyword)
                            .or(applier.bizName.containsIgnoreCase(searchKeyword))
            );
        }

        // 카테고리 필터
        if (StringUtils.hasText(category)) {
            whereBuilder.and(auth.saleCategory.eq(category));
        }

        query.where(whereBuilder);

        // 전체 카운트 조회 (최신 신청만)
        long total = query.fetchCount();

        List<SellerApplicationListDto> results = query
                .offset(pageable.getOffset())
                .limit(pageable.getPageSize())
                .orderBy(auth.createdAt.desc())
                .fetch();

        return new PageImpl<>(results, pageable, total);
    }
}