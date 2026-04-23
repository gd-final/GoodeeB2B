package com.goodee.b2b.chat;

import com.goodee.b2b.orderment.QOrderment;
import com.querydsl.core.BooleanBuilder;
import com.querydsl.jpa.impl.JPAQuery;
import com.querydsl.jpa.impl.JPAQueryFactory;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.domain.SliceImpl;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
@RequiredArgsConstructor
public class ChatParticipantRepositoryImpl implements ChatParticipantRepositoryForDsl{

    private final JPAQueryFactory factory;
    private final QChatParticipant chatParticipant = QChatParticipant.chatParticipant;
    private final QChatRoom chatRoom = QChatRoom.chatRoom;
    private final QChatMessage chatMessage = QChatMessage.chatMessage;
    private final QOrderment orderment = QOrderment.orderment;


    @Override
    public Slice<ChatParticipant> getMyAllChatInCondition(
            Long memberId,
            RoomType roomType,
            String roleType,
            Pageable pageable) {

        // 1. ID 조회 (pageSize + 1)
        List<Long> ids = factory
                .select(chatParticipant.id)
                .from(chatParticipant)
                .join(chatParticipant.chat, chatRoom)
                .where(getCondition(memberId, roomType, roleType))
                .orderBy(chatRoom.createdAt.asc())
                .offset(pageable.getOffset())
                .limit(pageable.getPageSize() + 1)
                .fetch();

        if (ids.isEmpty()) {
            return new SliceImpl<>(List.of(), pageable, false);
        }

        // 2. hasNext 판별
        boolean hasNext = ids.size() > pageable.getPageSize();

        if (hasNext) {
            ids.remove(ids.size() - 1);
        }

        // 3. fetch join 조회
        JPAQuery<ChatParticipant> contentQuery = factory
                .selectFrom(chatParticipant)
                .join(chatParticipant.chat, chatRoom).fetchJoin()
                .leftJoin(chatParticipant.lastReadMessage, chatMessage).fetchJoin();

        if ("PRODUCT".equals(roomType.name())) {
            contentQuery.leftJoin(chatRoom.orderment, orderment).fetchJoin();
        }

        List<ChatParticipant> content = contentQuery
                .where(chatParticipant.id.in(ids))
                .orderBy(chatRoom.createdAt.asc())
                .fetch();

        // 4. Slice 반환
        return new SliceImpl<>(content, pageable, hasNext);
    }

    private BooleanBuilder getCondition(Long memberId, RoomType roomType, String roleType){
        BooleanBuilder builder = new BooleanBuilder();

        builder.and(chatParticipant.member.id.eq(memberId));
        builder.and(chatRoom.roomType.eq(roomType));

        if ("PRODUCT".equals(roomType.name())) {
            if ("SELLER".equals(roleType)) {
                builder.and(orderment.sellerId.eq(memberId));
            } else if ("BUYER".equals(roleType)) {
                builder.and(orderment.buyerId.eq(memberId));
            }
        }

        return builder;
    }
}
