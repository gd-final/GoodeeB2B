package com.goodee.b2b.member;

import com.querydsl.core.BooleanBuilder;
import com.querydsl.core.QueryFactory;
import com.querydsl.core.types.Expression;
import com.querydsl.core.types.ExpressionUtils;
import com.querydsl.core.types.Projections;
import com.querydsl.core.types.dsl.BooleanExpression;
import com.querydsl.core.types.dsl.CaseBuilder;
import com.querydsl.core.types.dsl.NumberExpression;
import com.querydsl.jpa.impl.JPAQueryFactory;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class MemberRepositoryImpl implements MemberRepositoryForDsl {

    private final JPAQueryFactory factory;

    private final QMember member = QMember.member;
    private final QMemberAuthority memberA = QMemberAuthority.memberAuthority;
    private final QAuthority authority = QAuthority.authority;
    private final QueryFactory queryFactory;

    @Override
    public List<MemberResponseDto> getChildWithRole(String parentsEmail) {

        BooleanBuilder builder = memberConditions(parentsEmail);

        return factory
                .select(Projections.fields(
                        MemberResponseDto.class,
                        member.email,
                        member.name,
                        member.bizNo,
                        member.bizName,
                        member.bizCeo,
                        member.bizSector,
                        member.bizAddress,
                        member.bizTel,
                        member.managerName,
                        member.managerPhone,
                        member.status,
                        ExpressionUtils.as(roleExists("BUYER"), "buyer"),
                        ExpressionUtils.as(roleExists("SELLER"), "seller"),
                        member.parentsEmail
                ))
                .from(member)
                .leftJoin(memberA).on(memberA.member.eq(member))
                .leftJoin(memberA.authority, authority)
                .where(builder)
                .groupBy(
                        member.id,
                        member.email,
                        member.name,
                        member.bizNo,
                        member.bizName,
                        member.bizCeo,
                        member.bizSector,
                        member.bizAddress,
                        member.bizTel,
                        member.managerName,
                        member.managerPhone,
                        member.status,
                        member.parentsEmail
                )
                .fetch();
    }

    private Expression<Boolean> roleExists(String roleName) {
        NumberExpression<Integer> roleFlag = new CaseBuilder()
                .when(authority.authorityName.in(roleName, "FULL_RIGHT")).then(1)
                .otherwise(0);

        return roleFlag.max().eq(1);
    }

    private BooleanBuilder memberConditions(String parentsEmail){
        BooleanBuilder builder = new BooleanBuilder();

        builder.and(member.parentsEmail.isNotNull());
        builder.and(member.parentsEmail.eq(parentsEmail));
        builder.and(member.status.notIn(MemberStatus.DORMANT));

        return builder;
    }

    @Override
    public Page<MemberApprovalListDto> searchApprovalMembers(
            MemberApprovalSearchDto s, Pageable pageable) {

        QMember m = QMember.member;
        BooleanBuilder where = buildWhere(m, s);

        List<MemberApprovalListDto> content = factory
                .select(new QMemberApprovalListDto(
                        m.id, m.name, m.email, m.bizName, m.bizNo,
                        m.status, m.created
                ))
                .from(m)
                .where(where)
                .orderBy(m.created.asc())
                .offset(pageable.getOffset())
                .limit(pageable.getPageSize())
                .fetch();

        Long total = Optional.ofNullable(factory
                .select(m.count())
                .from(m)
                .where(where)
                .fetchOne()).orElse(0L);

        return new PageImpl<>(content, pageable, total);
    }

    @Override
    public Optional<MemberApprovalDetailDto> findApprovalDetailById(Long memberId) {
        QMember m = QMember.member;

        MemberApprovalDetailDto result = factory
                .select(new QMemberApprovalDetailDto(
                        m.id, m.name, m.email,
                        m.managerName, m.managerPhone, m.nation,
                        m.bizNo, m.bizName, m.bizCeo,
                        m.bizSector, m.bizAddress, m.bizTel,
                        m.status, m.created, m.updated
                ))
                .from(m)
                .where(m.id.eq(memberId))
                .fetchOne();

        return Optional.ofNullable(result);
    }

    private BooleanBuilder buildWhere(QMember m, MemberApprovalSearchDto s) {
        BooleanBuilder where = new BooleanBuilder();

        if (s.getStatus() != null) {
            where.and(m.status.eq(s.getStatus()));
        } else {
            where.and(m.status.in(
                    MemberStatus.PENDING_APPROVAL,
                    MemberStatus.REJECTED
            ));
        }

        if (StringUtils.hasText(s.getName())) {
            where.and(m.name.containsIgnoreCase(s.getName()));
        }
        if (StringUtils.hasText(s.getBizName())) {
            where.and(m.bizName.containsIgnoreCase(s.getBizName()));
        }
        if (StringUtils.hasText(s.getBizNo())) {
            where.and(m.bizNo.eq(s.getBizNo()));
        }

        return where;
    }

    @Override
    public Page<Member> searchMembers(MemberSearchDto s, Pageable pageable) {

        BooleanBuilder where = buildMemberSearchWhere(s);
        BooleanExpression authFilter = memberTypeCondition(s.getMemberType());
        boolean needAuthJoin = authFilter != null;

        // ===== 데이터 조회 =====
        var contentQuery = factory
                .selectFrom(member)
                .distinct();

        if (needAuthJoin) {
            contentQuery
                    .leftJoin(memberA).on(memberA.member.eq(member))
                    .leftJoin(memberA.authority, authority);
        }

        List<Member> content = contentQuery
                .where(where, authFilter)
                .orderBy(member.created.desc())
                .offset(pageable.getOffset())
                .limit(pageable.getPageSize())
                .fetch();

        // ===== 카운트 =====
        var countQuery = factory
                .select(member.countDistinct())
                .from(member);

        if (needAuthJoin) {
            countQuery
                    .leftJoin(memberA).on(memberA.member.eq(member))
                    .leftJoin(memberA.authority, authority);
        }

        Long total = Optional.ofNullable(countQuery
                .where(where, authFilter)
                .fetchOne()).orElse(0L);

        return new PageImpl<>(content, pageable, total);
    }

    private BooleanBuilder buildMemberSearchWhere(MemberSearchDto s) {
        BooleanBuilder where = new BooleanBuilder();

        // 특정 회원 포커스 (신고 카드 클릭 시) → 다른 조건 무시
        if (s.getMemberId() != null) {
            where.and(member.id.eq(s.getMemberId()));
            return where;
        }

        // 부모 계정만 (자식 계정 제외)
        where.and(member.parentsEmail.isNull());

        where.and(member.status.notIn(
                MemberStatus.PENDING_EMAIL,      // 이메일 미인증
                MemberStatus.PENDING_APPROVAL,   // 승인 대기
                MemberStatus.REJECTED            // 반려
        ));

        // 검색어 (OR)
        BooleanBuilder keyword = new BooleanBuilder();
        if (StringUtils.hasText(s.getMemberName())) {
            keyword.or(member.name.containsIgnoreCase(s.getMemberName().trim()));
        }
        if (StringUtils.hasText(s.getEmail())) {
            keyword.or(member.email.containsIgnoreCase(s.getEmail().trim()));
        }
        if (StringUtils.hasText(s.getBizName())) {
            keyword.or(member.bizName.containsIgnoreCase(s.getBizName().trim()));
        }
        if (keyword.hasValue()) {
            where.and(keyword);
        }

        // 상태 필터
        if (s.getStatus() != null) {
            where.and(member.status.eq(s.getStatus()));
        }

        // 가입일 범위
        if (s.getJoinedFrom() != null && s.getJoinedTo() != null) {
            where.and(member.created.between(
                    s.getJoinedFrom().atStartOfDay(),
                    s.getJoinedTo().plusDays(1).atStartOfDay()
            ));
        } else if (s.getJoinedFrom() != null) {
            where.and(member.created.goe(s.getJoinedFrom().atStartOfDay()));
        } else if (s.getJoinedTo() != null) {
            where.and(member.created.lt(s.getJoinedTo().plusDays(1).atStartOfDay()));
        }

        return where;
    }

    /**
     * 회원 유형 필터 (MemberAuthority 조인 시에만 적용)
     *  - BUYER  : BUYER / FULL_RIGHT 권한 보유
     *  - SELLER : SELLER / FULL_RIGHT 권한 보유
     *  - BOTH   : FULL_RIGHT (구매자+판매자 모두)
     *  - null   : 필터 없음 (조인도 생략)
     */
    private BooleanExpression memberTypeCondition(String memberType) {
        if (!StringUtils.hasText(memberType)) return null;

        return switch (memberType) {
            case "BUYER"  -> authority.authorityName.in("BUYER", "FULL_RIGHT");
            case "SELLER" -> authority.authorityName.in("SELLER", "FULL_RIGHT");
            case "BOTH"   -> authority.authorityName.eq("FULL_RIGHT");
            default       -> null;
        };
    }




}