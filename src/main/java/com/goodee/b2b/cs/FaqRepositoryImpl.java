package com.goodee.b2b.cs;

import com.querydsl.core.BooleanBuilder;
import com.querydsl.core.types.Projections;
import com.querydsl.jpa.impl.JPAQueryFactory;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
@RequiredArgsConstructor
public class FaqRepositoryImpl implements FaqRepositoryCustom {
    private final JPAQueryFactory queryFactory;

    @Override
    public Page<FaqListDto> findFaq(String tag, String searchType, String keyword, Pageable pageable) {
        QFaq faq = QFaq.faq;
        BooleanBuilder builder = new BooleanBuilder();

        // 삭제가 안됬고
        builder.and(faq.isDeleted.eq(false));

        if(tag != null && !tag.equals("all")) {
            builder.and(faq.tag.eq(FaqTagEnum.valueOf(tag)));
        }

        // 검색조건
        if(keyword != null && !keyword.isEmpty()){
                    builder.and(faq.question.containsIgnoreCase(keyword));
        }

        // 데이터 조회(dto로)
        // queryFactory = db 조회 시작
        // builder = 조건
        // offset = 건너뛸 갯수
        // limit = 몇개를 가져올지
        // .fetch = 결과를 가져옴
        List<FaqListDto> content = queryFactory
                .select(Projections.constructor(FaqListDto.class,
                        faq.faqId,
                        faq.tag,
                        faq.question,
                        faq.description
                ))
                .from(faq)
                .where(builder)
                .orderBy(faq.faqId.desc()
                )
                .offset(pageable.getOffset())
                .limit(pageable.getPageSize())
                .fetch();

        // 페이지 전체 개수(페이지네이션을 위함)
        Long total = queryFactory
                .select(faq.count())
                .from(faq)
                .where(builder)
                .fetchOne();

        return new PageImpl<>(content, pageable, total);

    }
}
