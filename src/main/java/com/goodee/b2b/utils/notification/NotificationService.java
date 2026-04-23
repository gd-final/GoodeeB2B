package com.goodee.b2b.utils.notification;

import com.goodee.b2b.member.Member;
import com.goodee.b2b.member.MemberRepository;
import com.goodee.b2b.member.MemberService;
import com.goodee.b2b.utils.ApiResponseDto;
import com.goodee.b2b.utils.encrypt.EncryptUtil;
import com.goodee.b2b.utils.exception.exs.AccessDeniedException;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.http.ResponseEntity;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final SimpMessagingTemplate messagingTemplate;
    private final NotificationHistoryRepository noticeR;
    private final NotificationRecipientRepository recipientR;
    private final MemberRepository memberR;

    private final MemberService memberS;

    public ResponseEntity<ApiResponseDto> getMyNotificationCount(Long memberId){
        // 저장용 임시 멤버 조회
        Member referMember = memberR.getReferenceById(memberId);
        // 전체 알림 중 Recipient에 없는 거 조회
        List<NotificationHistory> histories = noticeR.findNotRecipientByMemberId(memberId);
        for(NotificationHistory history : histories){
            NotificationRecipient recipient = NotificationRecipient.builder()
                    .notification(history)
                    .receiver(referMember)
                    .hasRead(false)
                    .readAt(null)
                    .deleted(false)
                    .deletedAt(null)
                    .build();

            recipientR.save(recipient);
        }
        Integer unReadCount = recipientR.countByReceiver_IdAndHasReadFalseAndDeletedFalse(memberId);

        return ResponseEntity.ok(ApiResponseDto.builder().success(true).message("안읽음 알림 조회 완료").data(unReadCount).build());
    }

    public ResponseEntity<ApiResponseDto> getMyNotification(Long memberId, Pageable pageable){
        // 저장용 임시 멤버 조회
        Member referMember = memberR.getReferenceById(memberId);
        // 전체 알림 중 Recipient에 없는 거 조회
        List<NotificationHistory> histories = noticeR.findNotRecipientByMemberId(memberId);
        for(NotificationHistory history : histories){
            NotificationRecipient recipient = NotificationRecipient.builder()
                    .notification(history)
                    .receiver(referMember)
                    .hasRead(false)
                    .readAt(null)
                    .deleted(false)
                    .deletedAt(null)
                    .build();

            recipientR.save(recipient);
        }

        // Recipient 중에 확인 대상 조회
        Slice<NotificationRecipient> notificationList = recipientR.findAllByReceiverId(memberId, pageable);

        List<NotificationResponseDto> responseList = notificationList.stream()
                .map(notification -> {
                    NotificationHistory notice = notification.getNotification();
                    return NotificationResponseDto.builder()
                            .recipientId(EncryptUtil.encrypt(notification.getId().toString()))
                            .type(notice.getType())
                            .title(notice.getTitle())
                            .content(notice.getContent())
                            .scope(notice.getScope())
                            .linkUrl(notice.getLinkUrl())
                            .important(notice.isImportant())
                            .created(notice.getCreated())
                            .read(notification.isHasRead())
                            .build();

                })
                .toList();

        Map<String, Object> responseData = new HashMap<>();
        responseData.put("content", responseList);          // 실제 데이터 목록
        responseData.put("hasNext", notificationList.hasNext()); // 다음 페이지 존재 여부
        return ResponseEntity.ok(ApiResponseDto.builder().success(true).message("알림 조회 완료").data(responseData).build());
    }

    @Transactional
    public void notifyUser(NotificationResponseDto sendMessage){

        sendMessage.setCreated(LocalDateTime.now());
        NotificationHistory notice = mappingToNotificationHistory(sendMessage);
        noticeR.save(notice);

        log.info("notice: {}", notice);
        log.info("sendMessage: {}", sendMessage);
        NotificationRecipient recipient = mappingToNotificationRecipient(notice, sendMessage.getTargetEmail());
        recipientR.save(recipient);

        sendMessage.setRecipientId(EncryptUtil.encrypt(recipient.getId().toString()));
        messagingTemplate.convertAndSendToUser(
                sendMessage.getTargetEmail(),
                "/queue/notifications",
                sendMessage
        );
    }

    @Transactional
    public void broadcast(NotificationResponseDto sendMessage){

        sendMessage.setCreated(LocalDateTime.now());

        NotificationHistory notificationHistory = mappingToNotificationHistory(sendMessage);
        noticeR.save(notificationHistory);

        messagingTemplate.convertAndSend("/topic/notifications", sendMessage);
    }

    @Transactional
    public ResponseEntity<ApiResponseDto> setReadNotification(String email, NotificationStatusRequestDto requestDto){

        String decryptId = EncryptUtil.decrypt(requestDto.getRecipientId());
        Long id = Long.parseLong(decryptId);
        NotificationRecipient notificationRecipient = recipientR.findById(id).orElseThrow(() -> new EntityNotFoundException("존재하지 않는 알림입니다."));

        Member member = memberS.findByEmail(email).orElseThrow(() -> new EntityNotFoundException("존재하지 않는 계정의 요청입니다."));
        if(!member.equals(notificationRecipient.getReceiver())) throw new AccessDeniedException("권한 없는 알림에 대한 접근 요청입니다.");

        notificationRecipient.setHasRead(requestDto.isRead());
        notificationRecipient.setReadAt(requestDto.getReadAt());

        return ResponseEntity.ok(ApiResponseDto.builder().success(true).message("읽음 처리 완료").build());
    }

    @Transactional
    public ResponseEntity<ApiResponseDto> setDeleteNotification(String email, NotificationStatusRequestDto requestDto){

        String decryptId = EncryptUtil.decrypt(requestDto.getRecipientId());
        Long id = Long.parseLong(decryptId);
        NotificationRecipient notificationRecipient = recipientR.findById(id).orElseThrow(() -> new EntityNotFoundException("존재하지 않는 알림입니다."));

        Member member = memberS.findByEmail(email).orElseThrow(() -> new EntityNotFoundException("존재하지 않는 계정의 요청입니다."));
        if(!member.equals(notificationRecipient.getReceiver())) throw new AccessDeniedException("권한 없는 알림에 대한 접근 요청입니다.");

        notificationRecipient.setDeleted(requestDto.isDeleted());
        notificationRecipient.setDeletedAt(requestDto.getDeletedAt());

        return ResponseEntity.ok(ApiResponseDto.builder().success(true).message("삭제 처리 완료").build());
    }

    @Transactional
    public ResponseEntity<ApiResponseDto> setReadAll(Long memberId){
//    public ResponseEntity<ApiResponseDto> setReadAll(String email, NotificationStatusRequestDto requestDto){


//        List<Long> ids = requestDto.getRecipientIds().stream()
//                .map(id -> Long.parseLong(EncryptUtil.decrypt(id)))
//                .toList();
//
//        List<NotificationRecipient> recipients = recipientR.findAllByIds(ids);

//        Member member = memberS.findByEmail(email).orElseThrow(() -> new EntityNotFoundException("존재하지 않는 계정의 요청입니다."));
        Member member = memberR.findById(memberId).orElseThrow(() -> new EntityNotFoundException("존재하지 않는 계정의 요청입니다."));
//        for (NotificationRecipient recipient : recipients) {
//            if (!member.equals(recipient.getReceiver())) {
//                throw new AccessDeniedException("권한 없는 알림에 대한 접근 요청입니다. ID: " + recipient.getId());
//            }
//
//            recipient.setRead(requestDto.isRead());
//            recipient.setReadAt(requestDto.getReadAt());
//        }
        // 다 읽어버려
        recipientR.allReadNotification(memberId);

        return ResponseEntity.ok(ApiResponseDto.builder().success(true).message("일괄 읽음 처리 완료").build());
    }

    @Transactional
    public ResponseEntity<ApiResponseDto> setDeleteAll(Long memberId){
//    public ResponseEntity<ApiResponseDto> setDeleteAll(String email, NotificationStatusRequestDto requestDto){


//        List<Long> ids = requestDto.getRecipientIds().stream()
//                .map(id -> Long.parseLong(EncryptUtil.decrypt(id)))
//                .toList();

//        List<NotificationRecipient> recipients = recipientR.findAllByIds(ids);

//        Member member = memberS.findByEmail(email).orElseThrow(() -> new EntityNotFoundException("존재하지 않는 계정의 요청입니다."));
        Member member = memberR.findById(memberId).orElseThrow(() -> new EntityNotFoundException("존재하지 않는 계정의 요청입니다."));
//        for (NotificationRecipient recipient : recipients) {
//            if (!member.equals(recipient.getReceiver())) {
//                throw new AccessDeniedException("권한 없는 알림에 대한 접근 요청입니다. ID: " + recipient.getId());
//            }
//
//            recipient.setDeleted(requestDto.isDeleted());
//            recipient.setDeletedAt(requestDto.getDeletedAt());
//        }
        // 진짜 다 지워버려
        recipientR.allClearNotification(memberId);

        return ResponseEntity.ok(ApiResponseDto.builder().success(true).message("일괄 삭제 처리 완료").build());
    }

    public NotificationHistory mappingToNotificationHistory(NotificationResponseDto saveData){
        return NotificationHistory.builder()
                .type(saveData.getType())
                .title(saveData.getTitle())
                .content(saveData.getContent())
                .linkUrl(saveData.getLinkUrl())
                .scope(saveData.getScope())
                .isImportant(saveData.isImportant())
                .created(saveData.getCreated() != null ? saveData.getCreated() : LocalDateTime.now())
                .build();
    }

    public NotificationRecipient mappingToNotificationRecipient(NotificationHistory notice, String receiver){
        Long memberId = memberR.findIdByEmail(receiver);
        Member receiveMember = memberR.getReferenceById(memberId);

        return NotificationRecipient.builder()
                .notification(notice)
                .receiver(receiveMember)
                .hasRead(false)
                .readAt(null)
                .deleted(false)
                .deletedAt(null)
                .build();
    }
}
