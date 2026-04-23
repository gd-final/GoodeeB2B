package com.goodee.b2b.member;

import com.querydsl.core.BooleanBuilder;
import com.querydsl.core.types.Projections;
import com.querydsl.jpa.impl.JPAQueryFactory;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
@RequiredArgsConstructor
public class MemberDestinationRepositoryImpl implements MemberDestinationRepositoryForDsl {

    private final JPAQueryFactory factory;
    private final QMemberDestination destination = QMemberDestination.memberDestination;
    private final QMemberDestinationSetting setting = QMemberDestinationSetting.memberDestinationSetting;
    private final QMember owner = QMember.member;

    @Override
    public List<MemberDestinationResponseDto> getMyDestination(List<Long> memberIds, Long calledId) {

        BooleanBuilder builder = getSelectFilter(destination, memberIds);
        return factory.select(Projections.constructor(MemberDestinationResponseDto.class,
                        destination.id,
                        destination.title,
                        destination.zipCode,
                        destination.address,
                        destination.detail,
                        setting.addressPrimary.coalesce(false),
                        owner.email
                        ))
                .from(destination)
                .leftJoin(destination.owner, owner)
                .leftJoin(setting).on(
                        setting.destination.eq(destination),
                        setting.owner.id.eq(calledId)
                )
                .where(builder)
                .orderBy(destination.id.asc())
                .fetch();
    }

    public BooleanBuilder getSelectFilter(QMemberDestination destination, List<Long> memberIds){
        BooleanBuilder builder = new BooleanBuilder();

        builder.and(destination.deleted.isFalse());
        builder.and(destination.owner.id.in(memberIds));

        return builder;
    }
}
