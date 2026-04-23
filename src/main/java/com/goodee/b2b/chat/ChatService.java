package com.goodee.b2b.chat;

import com.goodee.b2b.member.*;
import com.goodee.b2b.orderment.OrderHeaderListResponseDto;
import com.goodee.b2b.orderment.Orderment;
import com.goodee.b2b.orderment.OrdermentRepository;
import com.goodee.b2b.utils.ApiResponseDto;
import com.goodee.b2b.utils.encrypt.EncryptUtil;
import com.goodee.b2b.utils.exception.exs.AccessDeniedException;
import com.goodee.b2b.utils.exception.exs.DuplicatedException;
import com.goodee.b2b.utils.notification.NotificationResponseDto;
import com.goodee.b2b.utils.notification.NotificationService;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.http.ResponseEntity;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class ChatService {

    private final SimpMessagingTemplate messagingTemplate;

    private final NotificationService notificationS;
    private final MemberSanctionService sanctionS;

    private final ChatRoomRepository roomR;
    private final ChatParticipantRepository participantR;
    private final ChatMessageRepository messageR;
    private final MemberRepository memberR;
    private final OrdermentRepository orderR;
    private final ChatReportRepository reportR;
    private final MemberAuthorityRepository authorityR;
    private final MemberSanctionRepository sanctionR;

    public ResponseEntity<ApiResponseDto> tryDoubleCheck(Long memberId, String encryptedReportId, String encryptedChatId){
        Long reportId = Long.parseLong(EncryptUtil.decrypt(encryptedReportId));
        Long chatId = Long.parseLong(EncryptUtil.decrypt(encryptedChatId));

        if(reportR.existsByTargetIdAndId(memberId, reportId)) throw new AccessDeniedException("내가 신고 당한 채팅방");
        // 한 채팅방의 두명의 신고를 한명의 관리자가 처리하면 안됨
        if(participantR.findMyChat(memberId, chatId).isPresent()) throw new AccessDeniedException("이미 어느 한쪽의 신고를 접수 한 채팅방");
        return ResponseEntity.ok(ApiResponseDto.builder().success(true).message("내가 신고당한 채팅방 아님.").build());
    }

    @Transactional
    // 쿼리 한방에 가기엔 좀 빡세서 2번 조회로 정리(페이지 로딩 렌더링 데이터)
    public ResponseEntity<ApiResponseDto> getAllMyChat(Long memberId, String roleType, Pageable pageable){

        RoomType roomType = "USER".equals(roleType) ? RoomType.INQUIRY : RoomType.PRODUCT;

        // 참가한 채팅 목록 가져오기
        Slice<ChatParticipant> chatList = participantR.getMyAllChatInCondition(memberId, roomType, roleType, pageable);

        if (chatList.isEmpty()) {
            Map<String, Object> responseData = new HashMap<>();
            responseData.put("content", List.of());
            responseData.put("hasNext", chatList.hasNext());
            return ResponseEntity.ok(ApiResponseDto.builder().success(true).message("채팅방 없음").data(responseData).build());
        }

        // 참가한 채팅방의 마지막 메세지 가져오기
        List<Long> chatIds = chatList.stream().map(chatPart -> chatPart.getChat().getId()).toList();
        List<ChatMessage> lastMessageList = messageR.findLastMessagesInChats(chatIds);
        // 4. roomId -> latestMessage 맵 생성
        Map<Long, ChatMessage> messageMap = lastMessageList.stream()
                .collect(Collectors.toMap(
                        message -> message.getChat().getId(),
                        Function.identity()
                ));

        List<ChatItemResponseDto> list = chatList.stream()
                .map(chatPart -> mappingFromChatParticipantAndMessage(memberId, chatPart, messageMap.get(chatPart.getChat().getId())))
                .toList();

        Map<String, Object> responseData = new HashMap<>();
        responseData.put("content", list);
        responseData.put("hasNext", chatList.hasNext());
        return ResponseEntity.ok(ApiResponseDto.builder().success(true).message("내가 참가한 채팅방 조회 성공").data(responseData).build());
    }

    public ResponseEntity<ApiResponseDto> getAllUnAssignedReportChat(Long memberId, Pageable pageable){
        Slice<ChatReportItemResponseDto> unAssignedReports = reportR.getUnAssignedReports(memberId, pageable);

        for(ChatReportItemResponseDto dto : unAssignedReports){
            String reporterName = null;
            String targetName = null;
            if(dto.getOrderId() == null && dto.isAssignedAdmin()){
                reporterName = "문의자";
                targetName = "관리자";
            }
            else{
                reporterName = dto.getReporterName().equals(dto.getBuyerId().toString()) ? "구매자" : "판매자";
                targetName = dto.getTargetName().equals(dto.getBuyerId().toString()) ? "구매자" : "판매자";
                if(!dto.getTargetName().equals(dto.getSellerId().toString()) && "판매자".equals(targetName)) targetName = "알 수 없음";
            }
            dto.setReportTypeDescription(dto.getReportTypeDescription());
            dto.setReporterId(EncryptUtil.encrypt(dto.getReporterId()));
            dto.setEncryptChatId(EncryptUtil.encrypt(dto.getChatId().toString()));
            dto.setReportId(EncryptUtil.encrypt(dto.getReportId()));
            dto.setReporterName(reporterName);
            dto.setTargetName(targetName);
        }
        Map<String, Object> responseData = new HashMap<>();
        responseData.put("content", unAssignedReports.stream().toList());
        responseData.put("hasNext", unAssignedReports.hasNext());

        return ResponseEntity.ok(ApiResponseDto.builder().success(true).message("미배정 신고 채팅방 조회 완료").data(responseData).build());

    }

    public ResponseEntity<ApiResponseDto> getAllMyReportChat(Long memberId, Pageable pageable){
        Slice<ChatReportItemResponseDto> myReports = reportR.getMyReports(memberId, pageable);
        for (ChatReportItemResponseDto dto : myReports){
            String reporterName = null;
            String targetName = null;
            if(dto.getOrderId() == null && dto.isAssignedAdmin()){
                reporterName = "문의자";
                targetName = "관리자";
            }
            else{
                reporterName = dto.getReporterName().equals(dto.getBuyerId().toString()) ? "구매자" : "판매자";
                targetName = dto.getTargetName().equals(dto.getBuyerId().toString()) ? "구매자" : "판매자";
                if(!dto.getTargetName().equals(dto.getSellerId().toString()) && "판매자".equals(targetName)) targetName = "알 수 없음";
            }
            dto.setReportTypeDescription(dto.getReportTypeDescription());
            dto.setReporterId(EncryptUtil.encrypt(dto.getReporterId()));
            dto.setEncryptChatId(EncryptUtil.encrypt(dto.getChatId().toString()));
            dto.setReportId(EncryptUtil.encrypt(dto.getReportId()));
            dto.setReporterName(reporterName);
            dto.setTargetName(targetName);
        }

        Map<String, Object> responseData = new HashMap<>();
        responseData.put("content", myReports.stream().toList());
        responseData.put("hasNext", myReports.hasNext());

        return ResponseEntity.ok(ApiResponseDto.builder().success(true).message("내가 접수한 신고 채팅방 조회 완료").data(responseData).build());
    }

    public ResponseEntity<ApiResponseDto> getAllUnAssignedChat(Pageable pageable){
        Slice<ChatRoom> unsigendSlice = roomR.findAllByUnsignedInquiry(pageable);

        List<ChatItemResponseDto> unsignedList = unsigendSlice.stream()
                .map(room -> mappingUnAssignedChat(room))
                .toList();

        Map<String, Object> responseData = new HashMap<>();
        responseData.put("content", unsignedList);
        responseData.put("hasNext", unsigendSlice.hasNext());

        return ResponseEntity.ok(ApiResponseDto.builder().success(true).message("미배정 문의 채팅방 조회 성공").data(responseData).build());
    }

    public ChatItemResponseDto mappingUnAssignedChat(ChatRoom room){

        ChatItemResponseDto responseDto = ChatItemResponseDto.builder()
                .encryptChatId(EncryptUtil.encrypt(room.getId().toString()))
                .chatId(room.getId())
                .chatType(room.getRoomType().name())
                .inquiryType(room.getInquiryType().getDescription())
                .lastReadMessageId(null)
                .closed(room.isClosed())
                .partnerName("문의자")
                .orderId(null)
                .productName(null)
                .productImage(null)
                .build();

        Optional<ChatMessage> lastMessageInChat = messageR.findLastMessageInChat(room.getId());
        if(lastMessageInChat.isEmpty()) return responseDto;
        responseDto.setLastMessageId(lastMessageInChat.get().getId());
        responseDto.setLastMessage(lastMessageInChat.get().getContent());
        responseDto.setLastMessageTime(lastMessageInChat.get().getCreatedAt());
        return responseDto;
    }

    @Transactional
    // 채팅방 목록 더블클릭 시 메세지 가져오기(메세지만 로딩)
    public LoadMessagesResponseDto getMessagesOfChat(Long memberId, String encryptChatId){
        Long chatId = Long.parseLong(EncryptUtil.decrypt(encryptChatId));
        ChatParticipant part = participantR.findMyChat(memberId, chatId)
                .orElseThrow(() -> new EntityNotFoundException("조회하려는 채팅방 대상이 잘못되었습니다."));

        ChatMessage lastMessage = part.getLastReadMessage();
        if(lastMessage == null){
            // 마지막으로 읽은 메세지가 없으면 최신 30개
            // DESC로 뽑은 건 오름차순 맞춰줘야함
            LoadMessagesResponseDto responseDto = new LoadMessagesResponseDto();
            List<MessageResponseDto> messageList =  messageR.getLastMessages(chatId, PageRequest.of(0, 30))
                    .stream().sorted(Comparator.comparing(ChatMessage::getId))
                    .map(message -> mappingToMessageResponseDto(memberId, message))
                    .toList();
            responseDto.setMessagesOfChat(messageList);
            responseDto.setLastReadMessageId(null);
            return responseDto;
        }

        // 이전 20개 담기 -> 마지막 읽은 문자 담기 -> 다음 20개 담기
        // 이전 메세지는 DESC로 뽑아서 다시 오름차순
        List<ChatMessage> viewMessages = messageR.getBeforeMessages(chatId, lastMessage.getId(), PageRequest.of(0, 20));
        Collections.reverse(viewMessages);
        // 나머지 합치기
        viewMessages.add(lastMessage);
        viewMessages.addAll(messageR.getAfterMessages(chatId, lastMessage.getId(), PageRequest.of(0, 20)));

        // 마지막으로 읽은 메세지가 마지막 메세지가 아니라면 최신화 -> 잠시 대기, 프론트에서 스크롤 이벤트 감지해서 하는 게 자연스럽긴 함
//        if(!viewMessages.getLast().equals(lastMessage)){
//            part.setLastReadMessage(viewMessages.getLast());
//            participantR.save(part);
//            log.info("마지막 읽은 메세지 업데이트: {}", viewMessages.getLast());
//        }

        LoadMessagesResponseDto responseDto = new LoadMessagesResponseDto();
        List<MessageResponseDto> messageList = viewMessages.stream()
                .map(message -> mappingToMessageResponseDto(memberId, message))
                .toList();
        responseDto.setMessagesOfChat(messageList);
        responseDto.setLastReadMessageId(lastMessage.getId());

        return responseDto;
    }

    @Transactional
    public ResponseEntity<ApiResponseDto> getPrevMessages(Long memberId, String encryptChatId, Long beforeMessageId, Integer pageSize){
        Long chatId = Long.parseLong(EncryptUtil.decrypt(encryptChatId));
        ChatParticipant part = participantR.findMyChat(memberId, chatId)
                .orElseThrow(() -> new EntityNotFoundException("조회하려는 채팅방 대상이 잘못되었습니다."));

        pageSize = pageSize == null ? 20 : pageSize;
        // 이전 20개 담기 -> 마지막 읽은 문자 담기 -> 다음 20개 담기
        // 이전 메세지는 DESC로 뽑아서 다시 오름차순
        List<ChatMessage> viewMessages = messageR.getBeforeMessages(chatId, beforeMessageId, PageRequest.of(0, pageSize));
        Collections.reverse(viewMessages);

        List<MessageResponseDto> messages = viewMessages.stream().map(message -> mappingToMessageResponseDto(memberId, message))
                .toList();
        return ResponseEntity.ok(ApiResponseDto.builder().success(true).message("이전 메세지 로드 성공").data(messages).build());
    }

    @Transactional
    public ResponseEntity<ApiResponseDto> getNextMessages(Long memberId, String encryptChatId, Long afterMessageId, Integer pageSize){
        Long chatId = Long.parseLong(EncryptUtil.decrypt(encryptChatId));
        ChatParticipant part = participantR.findMyChat(memberId, chatId)
                .orElseThrow(() -> new EntityNotFoundException("조회하려는 채팅방 대상이 잘못되었습니다."));

        pageSize = pageSize == null ? 20 : pageSize;
        List<ChatMessage> viewMessages = messageR.getAfterMessages(chatId, afterMessageId, PageRequest.of(0, pageSize));

        List<MessageResponseDto> messages = viewMessages.stream().map(message -> mappingToMessageResponseDto(memberId, message))
                .toList();
        return ResponseEntity.ok(ApiResponseDto.builder().success(true).message("이전 메세지 로드 성공").data(messages).build());
    }

    @Transactional
    // 관리자 미배정 문의 채팅에 참가
    public ResponseEntity<ApiResponseDto> joinInInquiryChatRoom(Long memberId, String encryptChatRoomId){
        Long roomId = Long.parseLong(EncryptUtil.decrypt(encryptChatRoomId));

        ChatRoom chatRoom = roomR.findById(roomId).orElseThrow(() -> new EntityNotFoundException("존재하지 않는 채팅방입니다."));
        Member member = memberR.getReferenceById(memberId);
        if(member == null) throw new EntityNotFoundException("존재하지 않는 계정입니다.");

        chatRoom.setAssignedAdmin(true);
        roomR.save(chatRoom);

        ChatParticipant participant = ChatParticipant.builder()
                .chat(chatRoom)
                .member(member)
                .build();
        participantR.save(participant);

        return ResponseEntity.ok(ApiResponseDto.builder().success(true).message("채팅방 참가 성공").build());
    }

    @Transactional
    // 관리자 미배정 신고 채팅에 참가
    public ResponseEntity<ApiResponseDto> joinInReportChatRoom(Long memberId, String encryptChatRoomId, String encryptReportId){
        Long roomId = Long.parseLong(EncryptUtil.decrypt(encryptChatRoomId));
        Long reportId = Long.parseLong(EncryptUtil.decrypt(encryptReportId));

        ChatRoom chatRoom = roomR.findById(roomId).orElseThrow(() -> new EntityNotFoundException("존재하지 않는 채팅방입니다."));
        ChatReport report = reportR.findById(reportId).orElseThrow(() -> new EntityNotFoundException("존재하지 않는 신고 채팅방입니다."));
        Member member = memberR.getReferenceById(memberId);
        if(member == null) throw new EntityNotFoundException("존재하지 않는 계정입니다.");

        if(participantR.findMyChat(memberId, roomId).isPresent()) throw new AccessDeniedException("접근할 수 없는 신고 채팅방입니다.");

        chatRoom.setAssignedReport(true);
        roomR.save(chatRoom);

        ChatParticipant participant = ChatParticipant.builder()
                .chat(chatRoom)
                .member(member)
                .build();
        participantR.save(participant);

        report.setHandledBy(member);
        reportR.save(report);

        return ResponseEntity.ok(ApiResponseDto.builder().success(true).message("채팅방 참가 성공").build());
    }

    @Transactional
    // 채팅 종료
    public ResponseEntity<ApiResponseDto> closeChatRoom(Long memberId, String encryptChatId){
        Long chatId = Long.parseLong(EncryptUtil.decrypt(encryptChatId));

        if(!participantR.existsParticipant(chatId, memberId)) throw new AccessDeniedException("허용되지 않은 접근입니다.");

        ChatRoom chatRoom = roomR.findById(chatId).orElseThrow(() -> new EntityNotFoundException("존재하지 않는 채팅방입니다."));
        chatRoom.setClosed(true);
        roomR.save(chatRoom);

        // 상대방한테 보내야해
        // 채팅방 인원 목록 가져오기
        List<Member> receiverIds = participantR.findAllMemberByChatId(chatId);

        // 채팅방 아이템 가져오기
        ChatItemResponseDto itemDto = getCurrentChatItem(chatId);
        // 아이템에서 상태값 관리할거임
        for(Member receiver : receiverIds){
            messagingTemplate.convertAndSendToUser(
                    receiver.getEmail(),
                    "/chat/items",
                    itemDto
            );
        }

        return ResponseEntity.ok(ApiResponseDto.builder().success(true).message("변경 성공").build());
    }

    @Transactional
    // 신규 채팅방 생성 로직
    public ResponseEntity<ApiResponseDto> openNewChat(Long memberId, ChatStartRequestDto dto){
        // ChatRoom 생성
        ChatRoom room = null;
        if(RoomType.INQUIRY.equals(dto.getRoomType()) && dto.getInquiryType() != null){
            room = ChatRoom.builder()
                    .roomType(dto.getRoomType())
                    .inquiryType(dto.getInquiryType())
                    .orderment(null)
                    .closed(false)
                    .build();

        }
        else {
            Long orderId = Long.parseLong(EncryptUtil.decrypt(dto.getOrderId()));
            Orderment referenceOrder = orderR.getReferenceById(orderId);
            room = ChatRoom.builder()
                    .roomType(dto.getRoomType())
                    .inquiryType(null)
                    .orderment(referenceOrder)
                    .closed(false)
                    .build();
        }
        // ChatRoom 저장
        roomR.save(room);

        // 생성 member 조회, 채팅방 저장
        Member member = memberR.getReferenceById(memberId);
        ChatParticipant party = ChatParticipant.builder()
                .chat(room)
                .member(member)
                .lastReadMessage(null)
                .build();
        participantR.save(party);
        // 메세지 보낸 거 있으면 함께 저장
        ChatMessage message = null;
        if(dto.getMessage() != null && !dto.getMessage().isBlank()){
            message = ChatMessage.builder()
                    .chat(room)
                    .sender(member)
                    .content(dto.getMessage())
                    .deleted(false)
                    .deletedAt(null)
                    .build();

            messageR.save(message);

            party.setLastReadMessage(message);
            participantR.save(party);
        }
        // 구매채팅 || 판매채팅
        // 상대방도 추가
        Long partnerMemberId = null;
        ChatItemResponseDto partnerResponseDto = null;
        if(room.getRoomType().equals(RoomType.PRODUCT)){
            // 추가한 사람이 판매자일까 구매자일까
            Orderment orderment = room.getOrderment();
            if(memberId.equals(orderment.getBuyerId())){
                partnerMemberId = orderment.getSellerId();
            }
            else{
                partnerMemberId = orderment.getBuyerId();
            }
            // 파트너 채팅방 참가시키기
            Member partner = memberR.findById(partnerMemberId).orElseThrow(() -> new EntityNotFoundException("상대방이 유효한 계정이 아닙니다."));
            ChatParticipant partnerParty = ChatParticipant.builder()
                    .chat(room)
                    .member(partner)
                    .lastReadMessage(null)
                    .build();
            participantR.save(partnerParty);
            // 파트너한테 웹소켓 전달(실시간 반영)
            partnerResponseDto = mappingFromEntities(room, message, partnerMemberId);
            messagingTemplate.convertAndSendToUser(
                    partner.getEmail(),
                    "/chat/items",
                    partnerResponseDto
            );
            String notificationContent;
            // 구매자한테만 알림 보내기, 판매자도 알림 너무 많아질 듯
            if("판매자".equals(partnerResponseDto.getPartnerName())){
                NotificationResponseDto notificationResponseDto = NotificationResponseDto.builder()
                        .type("Chat")
                        .title("신규 채팅방 생성")
                        .content(partnerResponseDto.getPartnerName()+"가 새로운 채팅방을 생성했습니다.")
                        .scope("PRIVATE")
                        .linkUrl("/mypage/chat/buyer")
                        .important(true)
                        .targetEmail(partner.getEmail())
                        .read(false).build();
                notificationS.notifyUser(notificationResponseDto);
            }
        }
        else{
            ChatItemResponseDto responseDto = mappingUnAssignedChat(room);
            messagingTemplate.convertAndSend("/chat/items", responseDto);
            // 관리자한테 문의 채팅 알림 보내는 건 에바임 -> 양이 너무 많아서 업무 피로도 장난 아닐 듯
        }

        ChatItemResponseDto responseDto = mappingFromEntities(room, message, memberId);
        return ResponseEntity.ok(ApiResponseDto.builder().success(true).message("채팅방 생성 성공").data(responseDto).build());
    }



    // 구매 채팅, 판매 채팅 select List return
    public ResponseEntity<ApiResponseDto> getOrdersByBuyer(Long memberId, String role){
        // ordermentStatus가 구매확정이 아닌 거 && 이미 채팅 중인 주문 건이 아닌 것들 조회
        List<OrderHeaderListResponseDto> orderList = orderR.getMyOrderListNotConfirmed(memberId, role);

        return ResponseEntity.ok(ApiResponseDto.builder().success(true).message("주문 리스트 조회 완료").data(orderList).build());
    }

    @Transactional
    public ResponseEntity<ApiResponseDto> updateLastReadMessage(Long memberId, LastReadMessageUpdateDto dto){
        Long chatId = Long.parseLong(EncryptUtil.decrypt(dto.getChatId()));
        Long messageId = dto.getMessageId();

        ChatParticipant participant = participantR.findMyChat(memberId, chatId).orElseThrow(() -> new EntityNotFoundException("존재하지 않는 채팅방을 조회 중입니다."));
        participant.setLastReadMessage(messageR.getReferenceById(messageId));
        participantR.save(participant);

        return ResponseEntity.ok(ApiResponseDto.builder().success(true).message("읽은 메세지 최신화 성공").build());
    }

    // 웹소켓 최신화용(채팅방 목록 중 최신화 필요 아이템 1개)
    public ChatItemResponseDto getCurrentChatItem(Long chatId){
        ChatMessage lastMessage = messageR.findLastMessageInChat(chatId).orElseThrow(() -> new AccessDeniedException("올바르지 않은 경로에서의 요청일 수 있음"));

        return mappingFromMessage(lastMessage);
    }
    
    // 웹소켓 최신화용(채팅)
    public MessageResponseDto getCurrentMessage(Long memberId, Long chatId){
        ChatMessage lastestMessage = messageR.findTopByChat_IdOrderByIdDesc(chatId).orElseThrow(() -> new AccessDeniedException("올바르지 않은 경로에서의 요청일 수 있음"));

        return mappingToMessageResponseDto(memberId, lastestMessage);
    }

    @Transactional
    public void spreadChatItemAndMessage(Long memberId, ChatMessageDto dto) {

        Long chatId = Long.parseLong(EncryptUtil.decrypt(dto.getChatId()));

        boolean match = participantR.existsParticipant(chatId, memberId);
        if(!match) throw new AccessDeniedException("잘못 된 접근입니다.");

        ChatRoom chatRoom = roomR.findById(chatId).orElseThrow(() -> new EntityNotFoundException("존재하지 않는 채팅방입니다."));
        if(chatRoom.isClosed()) throw new AccessDeniedException("이미 종료 된 채팅방입니다.");

        Member member = memberR.getReferenceById(memberId);

        // 메세지 저장
        ChatMessage message = ChatMessage.builder()
                .chat(chatRoom)
                .sender(member)
                .content(dto.getContent())
                .createdAt(LocalDateTime.now())
                .deleted(false)
                .deletedAt(null)
                .build();
        messageR.save(message);

        // 채팅방 인원 목록 가져오기
        List<Member> receiverIds = participantR.findAllMemberByChatId(chatId);

        // 채팅방 아이템 가져오기
        ChatItemResponseDto itemDto = getCurrentChatItem(chatId);

        for(Member receiver : receiverIds){
            MessageResponseDto msgDto = MessageResponseDto.builder()
                    .messageId(message.getId())
                    .senderName(receiver.getId().equals(memberId) ? "나": "상대방")
                    .content(message.getContent())
                    .createdAt(message.getCreatedAt())
                    .build();

            if(chatRoom.getRoomType().equals(RoomType.INQUIRY) && chatRoom.isAssignedAdmin() == false){
                messagingTemplate.convertAndSend("/chat/items", itemDto);
            }
            else {
                messagingTemplate.convertAndSendToUser(
                        receiver.getEmail(),
                        "/chat/items",
                        itemDto
                );
            }

            messagingTemplate.convertAndSendToUser(
                    receiver.getEmail(),
                    "/chat/room/" + chatId,
                    msgDto
            );
        }

    }

    // 매핑 로직
    public ChatItemResponseDto mappingFromChatParticipantAndMessage(Long memberId, ChatParticipant participant, ChatMessage message){
        ChatRoom room = participant.getChat();
        String partnerName = null;
        ChatItemResponseDto responseDto = ChatItemResponseDto.builder()
                .encryptChatId(EncryptUtil.encrypt(room.getId().toString()))
                .chatId(room.getId())
                .chatType(room.getRoomType().name())
                .inquiryType(room.getInquiryType() != null ? room.getInquiryType().getDescription() : InquiryType.NOT_INQUIRY.getDescription())
                .closed(room.isClosed())
                .build();

        if(participant.getLastReadMessage() != null){
            responseDto.setLastReadMessageId(participant.getLastReadMessage().getId());
        }

        if(message != null){
            responseDto.setLastMessageId(message.getId());
            responseDto.setLastMessage(message.getContent());
            responseDto.setLastMessageTime(message.getCreatedAt());
        }

        if(participant.getChat().getRoomType().equals(RoomType.INQUIRY)){
            List<MemberAuthority> byMember = authorityR.findByMember(participant.getMember());
            Authority authority = byMember.getFirst().getAuthority();
            if(authority.getAuthorityName().equals("ADMIN")){
                partnerName = "문의자";
            }
            else partnerName = "관리자";
            responseDto.setPartnerName(partnerName);
        }
        else{
            partnerName = room.getOrderment().getSellerId().equals(memberId) ? "구매자" : "판매자";
            responseDto.setPartnerName(partnerName);

            responseDto.setOrderId(room.getOrderment().getOrderId());
            responseDto.setProductName(room.getOrderment().getProductDisplayName());
            responseDto.setProductImage("upload/" + room.getOrderment().getProductImage());
        }
        return responseDto;

    }

    // 현재 용도: 웹소켓 최신화 메서드에서 호출
    public ChatItemResponseDto mappingFromMessage(ChatMessage message){
        ChatRoom room = message.getChat();
        ChatItemResponseDto responseDto = ChatItemResponseDto.builder()
                .encryptChatId(EncryptUtil.encrypt(room.getId().toString()))
                .chatId(room.getId())
                .chatType(room.getRoomType().name())
                .inquiryType(room.getInquiryType() != null ? room.getInquiryType().getDescription() : InquiryType.NOT_INQUIRY.getDescription())
                .lastMessage(message.getContent())
                .lastMessageTime(message.getCreatedAt())
                .closed(room.isClosed())
                .build();
        if(room.getOrderment() != null){
            responseDto.setOrderId(room.getOrderment().getOrderId());
            responseDto.setProductName(room.getOrderment().getProductDisplayName());
            responseDto.setProductImage("upload/" + room.getOrderment().getProductImage());
        }

        return responseDto;
    }

    public MessageResponseDto mappingToMessageResponseDto(Long memberId, ChatMessage message){
        return MessageResponseDto.builder()
                .messageId(message.getId())
                .senderName(message.getSender().getId().equals(memberId) ? "나" : "상대방")
                .content(message.getContent())
                .createdAt(message.getCreatedAt())
                .build();
    }

    public ChatItemResponseDto mappingFromEntities(ChatRoom room, ChatMessage message, Long memberId){
        ChatItemResponseDto dto = ChatItemResponseDto.builder()
                .encryptChatId(EncryptUtil.encrypt(room.getId().toString()))
                .chatId(room.getId())
                .chatType(room.getRoomType().name())
                .inquiryType(room.getInquiryType() != null ? room.getInquiryType().getDescription() : null)
                .closed(room.isClosed())
                .build();
        if(message != null && !message.getContent().isBlank()){
            dto.setLastMessage(message.getContent());
            dto.setLastMessageTime(message.getCreatedAt());
        }
        if(room.getRoomType().equals(RoomType.INQUIRY)){
            dto.setPartnerName("관리자");
        }
        else{
            String partnerName = room.getOrderment().getSellerId().equals(memberId) ? "구매자" : "판매자";
            dto.setPartnerName(partnerName);

            dto.setOrderId(room.getOrderment().getOrderId());
            dto.setProductName(room.getOrderment().getProductDisplayName());
            dto.setProductImage("upload/" + room.getOrderment().getProductImage());
        }

        return dto;
    }


    @Transactional
    // 신고하기
    public ResponseEntity<ApiResponseDto> reportPartner(Long memberId, ChatReportDto reportDto){
        Long chatId = Long.parseLong(EncryptUtil.decrypt(reportDto.getChatId()));

        if(reportR.existsByChatIdAndReporterId(chatId, memberId)) throw new DuplicatedException("이미 신고한 채팅방입니다.");

        if(participantR.findMyChat(memberId, chatId).isEmpty()) throw new EntityNotFoundException("귀하는 해당 채팅방 멤버가 아닙니다.");

        List<Member> allMemberByChatId = participantR.findAllMemberByChatId(chatId);
        if (allMemberByChatId == null || allMemberByChatId.size() < 1) throw new EntityNotFoundException("존재하지 않는 채팅방입니다.");

        Member partner = null;
        for(Member member : allMemberByChatId){
            if(memberId.equals(member.getId())) continue;
            partner = member;
        }

        if(partner == null) throw new EntityNotFoundException("상대방이 존재하지 않는 채팅방입니다.");

        ChatRoom chatRoom = roomR.findById(chatId).orElseThrow(() -> new EntityNotFoundException("존재하지 않는 채팅방입니다."));
        ChatReport reports = com.goodee.b2b.chat.ChatReport.builder()
                .chat(chatRoom)
                .reporter(memberR.getReferenceById(memberId))
                .target(partner)
                .reportType(reportDto.getReportType())
                .content(reportDto.getContent())
                .build();
        reportR.save(reports);

        Orderment orderment = chatRoom.getOrderment();
        String reporterName = null;
        String targetName = null;
        if(orderment == null && chatRoom.isAssignedAdmin()) targetName = "관리자";
        if(targetName != null) reporterName = "문의자";
        else{
            reporterName = orderment.getBuyerId().equals(memberId) ? "구매자" : "판매자";
            targetName = orderment.getBuyerId().equals(partner.getId()) ? "구매자" : "판매자";
            if("판매자".equals(targetName) && !orderment.getSellerId().equals(partner.getId())) targetName = "알 수 없음";
        }
        ChatReportItemResponseDto responseDto = ChatReportItemResponseDto.builder()
                .encryptChatId(reportDto.getChatId())
                .chatId(chatId)
                .chatType(chatRoom.getRoomType().name())
                .inquiryType("INQUIRY".equals(chatRoom.getRoomType().name()) ? chatRoom.getInquiryType().getDescription() : null)
                .closed(chatRoom.isClosed())
                .assignedAdmin(chatRoom.isAssignedAdmin())
                .reporterId(EncryptUtil.encrypt(memberId.toString()))
                .reportType(reports.getReportType())
                .reportTypeDescription(reports.getReportType().getDescription())
                .reportContent(reports.getContent())
                .resolved(reports.isResolved())
                .reporterName(reporterName)
                .targetName(targetName)
                .reportId(EncryptUtil.encrypt(reports.getId().toString()))
                .assignedReport(chatRoom.isAssignedReport())
                .reportedAt(reports.getCreatedAt())
                .build();
        if (orderment != null){
            responseDto.setOrderId(orderment.getOrderId());
            responseDto.setBuyerId(orderment.getBuyerId().toString());
            responseDto.setSellerId(orderment.getSellerId().toString());
            responseDto.setProductName(orderment.getProductDisplayName());
        }
        messagingTemplate.convertAndSend("/chat/report/items", responseDto);

        return ResponseEntity.ok(ApiResponseDto.builder().success(true).message("신고가 정상적으로 접수되었습니다.").build());
    }

    @Transactional
    // 신고 결과 반영
    public ResponseEntity<ApiResponseDto> resolveReport(Long memberId, ChatReportResolveDto resolveDto){

        Long chatId = Long.parseLong(EncryptUtil.decrypt(resolveDto.getChatId()));
        Long reportId = Long.parseLong(EncryptUtil.decrypt(resolveDto.getReportId()));

        ChatRoom chatRoom = roomR.findById(chatId).orElseThrow(() -> new EntityNotFoundException("존재하지 않는 채팅방입니다."));
        ChatReport report = reportR.findById(reportId).orElseThrow(() -> new EntityNotFoundException("존재하지 않는 신고 채팅입니다"));

        String sanctionTarget = resolveDto.getSanctionName();
        Member targetMember = sanctionTarget.startsWith("신고자") ? report.getReporter() : report.getTarget();

        report.setResolved(true);
        report.setHandledBy(memberR.getReferenceById(memberId));
        report.setSanctionTarget(targetMember);
        report.setSanctionLevel(resolveDto.getSanctionLevel());
        report.setSanctionReason(resolveDto.getReason());
        reportR.save(report);

        MemberSanctionRequestDto requestDto = MemberSanctionRequestDto.builder()
                .targetMemberId(targetMember.getId())
                .targetMember(targetMember)
                .reporterMemberId(report.getReporter().getId())
                .reporterMember(report.getReporter())
                .adminMemberId(memberId)
                .sanctionLevel(resolveDto.getSanctionLevel())
                .reason(resolveDto.getReason())
                .build();

        SanctionLevel sanctionLevel = resolveDto.getSanctionLevel();
        if(sanctionLevel.equals(SanctionLevel.WARNING)){
            return sanctionS.warningPenalty(requestDto);
        }

        String faultPosition = null;
        if (chatRoom.getOrderment() != null){
            Orderment orderment = chatRoom.getOrderment();
            if(orderment.getBuyerId().equals(targetMember.getId())){
                faultPosition = "BUYER";
            } else if (orderment.getSellerId().equals(targetMember.getId())) {
                faultPosition = "SELLER";
            }
            else faultPosition = "ADMIN";
        }
        requestDto.setFaultPosition(faultPosition);
        if("ADMIN".equals(faultPosition)) return sanctionS.adminPenalty(requestDto);

        String[] sanctions = sanctionLevel.name().split("_");
        if("All".equals(sanctions[2])){
            return sanctionS.allPenalty(requestDto);
        }
        else return sanctionS.onlyTargetPenalty(requestDto);
    }

}
