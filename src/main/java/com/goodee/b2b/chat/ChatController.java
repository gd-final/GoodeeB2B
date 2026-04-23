package com.goodee.b2b.chat;

import com.goodee.b2b.security.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;

import java.security.Principal;

@Controller
@RequiredArgsConstructor
@Slf4j
public class ChatController {

    private final ChatService chatS;
    private final SimpMessagingTemplate messagingTemplate;

    @MessageMapping("/app/chat/send")
    public void receiveClient(ChatMessageDto dto, Principal principal){
        receiveToClient(dto, principal);
    }
    @MessageMapping("/chat/send")
    public void receiveToClient(ChatMessageDto dto, Principal principal){
        // 1. Principal을 Authentication으로 변환
        Authentication authentication = (Authentication) principal;

        // 2. Authentication 내부에 저장된 UserDetails 객체를 추출
        Object principalDetails = authentication.getPrincipal();

        if (principalDetails instanceof CustomUserDetails) {
            CustomUserDetails user = (CustomUserDetails) principalDetails;
            Long memberId = user.getMemberId();
            try {
                chatS.spreadChatItemAndMessage(memberId, dto);
            } catch (Exception e) {
                log.error("메세지 전송 중 실패: {}", e.getMessage());
                messagingTemplate.convertAndSendToUser(
                    user.getUsername(),
                    "/chat/error",
                    MessageResponseDto.builder()
                        .content("메시지 전송에 실패했습니다. 잠시 후 다시 시도해주세요.")
                        .build()
                );
            }
        } else {
            // 예외 처리 또는 익명 사용자 처리
        }
    }
}
