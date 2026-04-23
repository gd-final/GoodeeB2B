package com.goodee.b2b.chat;

import com.goodee.b2b.orderment.QOrderment;
import com.querydsl.core.BooleanBuilder;
import com.querydsl.core.types.Projections;
import com.querydsl.jpa.JPAExpressions;
import com.querydsl.jpa.impl.JPAQueryFactory;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.domain.SliceImpl;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
@RequiredArgsConstructor
public class ChatReportRepositoryImpl implements ChatReportRepositoryForDsl {

    private final JPAQueryFactory queryFactory;

    private final QChatRoom chatRoom = QChatRoom.chatRoom;
    private final QChatReport chatReport = QChatReport.chatReport;
    private final QChatParticipant participant = QChatParticipant.chatParticipant;
    private final QOrderment orderment = QOrderment.orderment;

    @Override
    public Slice<ChatReportItemResponseDto> getUnAssignedReports(Long memberId, Pageable pageable) {

        var myChatIds = JPAExpressions
                .select(participant.chat.id)
                .from(participant)
                .where(participant.member.id.eq(memberId));

        BooleanBuilder builder = new BooleanBuilder();
        builder.and(chatReport.resolved.isFalse());
        builder.and(chatRoom.assignedReport.isFalse());
        builder.and(chatRoom.id.notIn(myChatIds));

        List<ChatReportItemResponseDto> content = queryFactory
                .select(Projections.fields(
                        ChatReportItemResponseDto.class,
                        chatRoom.id.as("chatId"),
                        chatRoom.roomType.stringValue().as("chatType"),
                        chatRoom.inquiryType.stringValue().as("inquiryType"),
                        chatRoom.closed.as("closed"),

                        orderment.orderId.as("orderId"),
                        orderment.buyerId.stringValue().as("buyerId"),
                        orderment.sellerId.stringValue().as("sellerId"),
                        chatRoom.assignedAdmin.as("assignedAdmin"),
                        orderment.productName.as("productName"),

                        chatReport.reporter.id.stringValue().as("reporterId"),
                        chatReport.reportType.as("reportType"),
                        chatReport.content.as("reportContent"),
                        chatReport.resolved.as("resolved"),
                        chatReport.reporter.id.stringValue().as("reporterName"),
                        chatReport.target.id.stringValue().as("targetName"),
                        chatRoom.assignedReport.as("assignedReport"),
                        chatReport.id.stringValue().as("reportId"),
                        chatReport.createdAt.as("reportedAt")
                ))
                .from(chatReport)
                .join(chatReport.chat, chatRoom)
                .leftJoin(chatRoom.orderment, orderment)
                .where(builder)
                .orderBy(chatReport.createdAt.asc())
                .offset(pageable.getOffset())
                .limit(pageable.getPageSize() + 1)
                .fetch();

        boolean hasNext = content.size() > pageable.getPageSize();
        if (hasNext) {
            content.remove(content.size() - 1);
        }

        return new SliceImpl<>(content, pageable, hasNext);
    }

    @Override
    public Slice<ChatReportItemResponseDto> getMyReports(Long memberId, Pageable pageable) {

        BooleanBuilder builder = new BooleanBuilder();
        builder.and(chatReport.resolved.isFalse());
        builder.and(chatReport.handledBy.id.eq(memberId));

        List<ChatReportItemResponseDto> content = queryFactory
                .select(Projections.fields(
                        ChatReportItemResponseDto.class,
                        chatRoom.id.as("chatId"),
                        chatRoom.roomType.stringValue().as("chatType"),
                        chatRoom.inquiryType.stringValue().as("inquiryType"),
                        chatRoom.closed.as("closed"),

                        orderment.orderId.as("orderId"),
                        orderment.buyerId.stringValue().as("buyerId"),
                        orderment.sellerId.stringValue().as("sellerId"),
                        chatRoom.assignedAdmin.as("assignedAdmin"),
                        orderment.productName.as("productName"),

                        chatReport.reporter.id.stringValue().as("reporterId"),
                        chatReport.reportType.as("reportType"),
                        chatReport.content.as("reportContent"),
                        chatReport.resolved.as("resolved"),
                        chatReport.reporter.id.stringValue().as("reporterName"),
                        chatReport.target.id.stringValue().as("targetName"),
                        chatRoom.assignedReport.as("assignedReport"),
                        chatReport.id.stringValue().as("reportId"),
                        chatReport.createdAt.as("reportedAt")
                ))
                .from(chatReport)
                .join(chatReport.chat, chatRoom)
                .leftJoin(chatRoom.orderment, orderment)
                .where(builder)
                .orderBy(chatReport.createdAt.asc())
                .offset(pageable.getOffset())
                .limit(pageable.getPageSize() + 1)
                .fetch();

        boolean hasNext = content.size() > pageable.getPageSize();
        if (hasNext) {
            content.remove(content.size() - 1);
        }

        return new SliceImpl<>(content, pageable, hasNext);
    }
}