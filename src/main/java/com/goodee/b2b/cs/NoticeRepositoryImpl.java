package com.goodee.b2b.cs;

import com.querydsl.core.BooleanBuilder;
import com.querydsl.core.types.Projections;
import com.querydsl.jpa.impl.JPAQueryFactory;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class NoticeRepositoryImpl implements NoticeRepositoryCustom {

    private final JPAQueryFactory queryFactory;
    @Override
    public Page<NoticeListDto> findNotice(String tag, String searchType, String keyword, Pageable pageable) {
        QNotice notice = QNotice.notice;

        BooleanBuilder builder = new BooleanBuilder();

        // 삭제가 안됬고
        builder.and(notice.isDeleted.eq(false));

        // 태그가 all이 아니면 그 태그만 필터링
        if(tag != null && !tag.equals("all")) {
            builder.and(notice.tag.eq(NoticeTagEnum.valueOf(tag)));
        }

        // 검색조건
        if(keyword != null && !keyword.isEmpty()){
            switch (searchType){
                case "title":
                    builder.and(notice.title.containsIgnoreCase(keyword));
                    break;
                case "content":
                    builder.and(notice.content.containsIgnoreCase(keyword));
                    break;
                case "all":
                    builder.and(
                            notice.title.containsIgnoreCase(keyword)
                                    .or(notice.content.containsIgnoreCase(keyword))
                    );
                    break;
            }
        }

        // 데이터 조회(dto로)
        // queryFactory = db 조회 시작
        // builder = 조건
        // offset = 건너뛸 갯수
        // limit = 몇개를 가져올지
        // .fetch = 결과를 가져옴
        List<NoticeListDto> content = queryFactory
                .select(Projections.constructor(NoticeListDto.class,
                        notice.noticeId,
                        notice.tag,
                        notice.title,
                        notice.createdAt,
                        notice.updatedAt,
                        notice.isImportant
                        ))
                .from(notice)
                .where(builder)
                .orderBy(notice.isImportant.desc(), notice.noticeId.desc()
                )
                .offset(pageable.getOffset())
                .limit(pageable.getPageSize())
                .fetch();

        // 페이지 전체 개수(페이지네이션을 위함)
        Long total = queryFactory
                .select(notice.count())
                .from(notice)
                .where(builder)
                .fetchOne();

        return new PageImpl<>(content, pageable, total);
    }


}
