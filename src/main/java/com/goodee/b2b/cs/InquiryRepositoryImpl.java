package com.goodee.b2b.cs;

import com.querydsl.core.BooleanBuilder;
import com.querydsl.jpa.impl.JPAQueryFactory;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
@RequiredArgsConstructor
public class InquiryRepositoryImpl implements InquiryRepositoryCustom {

    private final JPAQueryFactory queryFactory;

    // inquiry 목록 조회(유저/관리자 공용)
    // memberId가 있으면 내 글만, 없으면 전체 글 조회
    @Override
    public Page<Inquiry> findInquiryList(Long memberId, String type, String status, String searchType, String keyword, Pageable pageable) {
        QInquiry inquiry = QInquiry.inquiry;
        BooleanBuilder builder = new BooleanBuilder();

        // 유저 목록이면 본인 글만 조회
        if (memberId != null) {
            builder.and(inquiry.memberId.eq(memberId));
        }

        // 문의 유형 필터(전체)
        if (type != null && !type.equals("all")) {
            builder.and(inquiry.type.eq(InquiryTypeEnum.valueOf(type)));
        }

        // 답변 상태 필터(대기, 재질문, 답변완료, 마감)
        if (status != null && !status.equals("all")) {
            if ("PENDING".equals(status)) {
                builder.and(
                        inquiry.inquiryStatusEnum.eq(InquiryStatusEnum.PENDING)
                                .or(inquiry.inquiryStatusEnum.eq(InquiryStatusEnum.REQUESTION))
                );
            } else {
                builder.and(inquiry.inquiryStatusEnum.eq(InquiryStatusEnum.valueOf(status)));
            }
        }


        // 제목/내용 검색
        if (keyword != null && !keyword.isBlank()) {
            switch (searchType) {
                case "title" -> builder.and(inquiry.title.containsIgnoreCase(keyword));
                case "content" -> builder.and(inquiry.content.containsIgnoreCase(keyword));
                default -> builder.and(
                        inquiry.title.containsIgnoreCase(keyword)
                                .or(inquiry.content.containsIgnoreCase(keyword))
                );
            }
        }

        // 최신 글이 먼저 보이도록 createdAt desc 정렬
        List<Inquiry> content = queryFactory
                .selectFrom(inquiry)
                .where(builder)
                .orderBy(inquiry.createdAt.desc())
                .offset(pageable.getOffset())
                .limit(pageable.getPageSize())
                .fetch();

        // 페이지네이션용 전체 개수 조회
        Long total = queryFactory
                .select(inquiry.count())
                .from(inquiry)
                .where(builder)
                .fetchOne();

        return new PageImpl<>(content, pageable, total == null ? 0L : total);
    }



}
