package com.goodee.b2b.chat;

import com.goodee.b2b.security.CustomUserDetails;
import com.goodee.b2b.utils.ApiResponseDto;
import com.goodee.b2b.utils.encrypt.EncryptUtil;
import com.goodee.b2b.utils.exception.exs.AccessDeniedException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequiredArgsConstructor
@Slf4j
@RequestMapping("/api/chat")
public class ApiChatController {

    private final ChatService chatS;

    @GetMapping("/rooms/buyer")
    public ResponseEntity<ApiResponseDto> getBuyerRooms(@AuthenticationPrincipal CustomUserDetails user,
                                                          @PageableDefault(size = 10) Pageable pageable){
        return chatS.getAllMyChat(user.getMemberId(), "BUYER", pageable);
    }
    @GetMapping("/rooms/seller")
    public ResponseEntity<ApiResponseDto> getSellerRooms(@AuthenticationPrincipal CustomUserDetails user,
                                                          @PageableDefault(size = 10) Pageable pageable){
        return chatS.getAllMyChat(user.getMemberId(), "SELLER", pageable);
    }
    @GetMapping("/rooms/inquiry")
    public ResponseEntity<ApiResponseDto> getInquiryRooms(@AuthenticationPrincipal CustomUserDetails user,
                                                          @PageableDefault(size = 10) Pageable pageable){
        return chatS.getAllMyChat(user.getMemberId(), "USER", pageable);
    }

    // 채팅방 목록 더블클릭 시 요청됨
    @GetMapping("/messages")
    public ResponseEntity<ApiResponseDto> getMessages(@AuthenticationPrincipal CustomUserDetails user,
                                                      @RequestParam String chatId,
                                                      @RequestParam(name = "reporterId", required = false) String reporterId){

        Long memberId = user.getMemberId();
        if("ADMIN".equals(user.getAuthorities().getFirst().getAuthority()) && reporterId != null){
            memberId = Long.parseLong(EncryptUtil.decrypt(reporterId));
            log.info("멤버 아이디 복호화 성공");
        }
        // 일단 다른 데서 쓸 수도 있으니까 ResponseEntity 말고 Dto로 여기에 받아봐
        LoadMessagesResponseDto messagesOfChat = chatS.getMessagesOfChat(memberId, chatId);
        return ResponseEntity.ok(ApiResponseDto.builder().success(true).message("채팅방 메세지 조회 성공").data(messagesOfChat).build());
    }

    // 상위로 스크롤 시 이전 메세지 조회
    @GetMapping("/messages/prev")
    public ResponseEntity<ApiResponseDto> getPrevMessages(@AuthenticationPrincipal CustomUserDetails user,
                                                          @RequestParam String chatId,
                                                          @RequestParam Long beforeMessageId,
                                                          @RequestParam(name = "pageSize", required = false) Integer pageSize){

        return chatS.getPrevMessages(user.getMemberId(), chatId, beforeMessageId, pageSize);
    }

    // 바닥으로 스크롤 시 다음 메세지 조회
    @GetMapping("/messages/next")
    public ResponseEntity<ApiResponseDto> getNextMessages(@AuthenticationPrincipal CustomUserDetails user,
                                                          @RequestParam String chatId,
                                                          @RequestParam Long afterMessageId,
                                                          @RequestParam(name = "pageSize", required = false) Integer pageSize){

        return chatS.getNextMessages(user.getMemberId(), chatId, afterMessageId, pageSize);
    }


    @PostMapping("/close")
    public ResponseEntity<ApiResponseDto> closeChatRoom(@AuthenticationPrincipal CustomUserDetails user,
                                                        @RequestBody Map<String, String> body){
        log.info("/api/chat/close 진입");
        return chatS.closeChatRoom(user.getMemberId(), body.get("chatId"));
    }

    @PostMapping("/start/inquiry")
    public ResponseEntity<ApiResponseDto> postInquiry(@AuthenticationPrincipal CustomUserDetails user,
                                                      @RequestBody ChatStartRequestDto dto){
        dto.setRoomType(RoomType.INQUIRY);
        return chatS.openNewChat(user.getMemberId(), dto);
    }

    @PostMapping("/start/product")
    public ResponseEntity<ApiResponseDto> postProduct(@AuthenticationPrincipal CustomUserDetails user,
                                                      @RequestBody ChatStartRequestDto dto){
        dto.setRoomType(RoomType.PRODUCT);
        return chatS.openNewChat(user.getMemberId(), dto);
    }

    @GetMapping("/orders/buyer")
    public ResponseEntity<ApiResponseDto> getOrdersByBuyer(@AuthenticationPrincipal CustomUserDetails user){
        return chatS.getOrdersByBuyer(user.getMemberId(), "BUYER");
    }

    @GetMapping("/orders/seller")
    public ResponseEntity<ApiResponseDto> getOrdersBySeller(@AuthenticationPrincipal CustomUserDetails user){
        return chatS.getOrdersByBuyer(user.getMemberId(), "SELLER");
    }

    @PostMapping("/lastestMessage")
    public ResponseEntity<ApiResponseDto> updateLastReadMessage(@AuthenticationPrincipal CustomUserDetails user,
                                                                @RequestBody LastReadMessageUpdateDto lastReadMessage){
        return chatS.updateLastReadMessage(user.getMemberId(), lastReadMessage);
    }

    @PostMapping("/report")
    public ResponseEntity<ApiResponseDto> postReport(@AuthenticationPrincipal CustomUserDetails user,
                                                     @RequestBody ChatReportDto reportDto){
        return chatS.reportPartner(user.getMemberId(), reportDto);
    }

    @GetMapping("/admin/unassigned")
    public ResponseEntity<ApiResponseDto> getUnAssignedChatRoom(@AuthenticationPrincipal CustomUserDetails user,
                                                                @PageableDefault(size = 10)Pageable pageable){
        if(!"ADMIN".equals(user.getAuthorities().getFirst().getAuthority())) throw new AccessDeniedException("허용되지 않은 접근입니다.");
        return chatS.getAllUnAssignedChat(pageable);
    }

    @GetMapping("/admin/mine")
    public ResponseEntity<ApiResponseDto> getMyInquiryChatRoom(@AuthenticationPrincipal CustomUserDetails user,
                                                               @PageableDefault(size = 10) Pageable pageable){
        if(!"ADMIN".equals(user.getAuthorities().getFirst().getAuthority())) throw new AccessDeniedException("허용되지 않은 접근입니다.");
        return chatS.getAllMyChat(user.getMemberId(), "USER", pageable);
    }

    @PostMapping("/admin/join")
    public ResponseEntity<ApiResponseDto> postJoin(@AuthenticationPrincipal CustomUserDetails user,
                                                   @RequestBody Map<String, String> body){
        if(!"ADMIN".equals(user.getAuthorities().getFirst().getAuthority())) throw new AccessDeniedException("허용되지 않은 접근입니다.");
        return chatS.joinInInquiryChatRoom(user.getMemberId(), body.get("chatId"));
    }

    @GetMapping("/admin/reports/unassigned")
    public ResponseEntity<ApiResponseDto> getUnAssignedReportChatRoom(@AuthenticationPrincipal CustomUserDetails user,
                                                                      @PageableDefault(size = 10) Pageable pageable){
        if(!"ADMIN".equals(user.getAuthorities().getFirst().getAuthority())) throw new AccessDeniedException("허용되지 않은 접근입니다.");
        return chatS.getAllUnAssignedReportChat(user.getMemberId(), pageable);
    }

    @GetMapping("/admin/reports/mine")
    public ResponseEntity<ApiResponseDto> getMyReportChatRoom(@AuthenticationPrincipal CustomUserDetails user,
                                                              @PageableDefault(size = 10) Pageable pageable){
        if(!"ADMIN".equals(user.getAuthorities().getFirst().getAuthority())) throw new AccessDeniedException("허용되지 않은 접근입니다.");
        return chatS.getAllMyReportChat(user.getMemberId(), pageable);
    }

    @PostMapping("/admin/report/join")
    public ResponseEntity<ApiResponseDto> joinReport(@AuthenticationPrincipal CustomUserDetails user,
                                                     @RequestBody Map<String, String> body){
        if(!"ADMIN".equals(user.getAuthorities().getFirst().getAuthority())) throw new AccessDeniedException("허용되지 않은 접근입니다.");
        return chatS.joinInReportChatRoom(user.getMemberId(), body.get("chatId"), body.get("reportId"));
    }

    @PostMapping("/admin/report/dbCheck")
    public ResponseEntity<ApiResponseDto> checkTarget(@AuthenticationPrincipal CustomUserDetails user,
                                                      @RequestBody Map<String, String> body){
        if(!"ADMIN".equals(user.getAuthorities().getFirst().getAuthority())) throw new AccessDeniedException("허용되지 않은 접근입니다.");
        return chatS.tryDoubleCheck(user.getMemberId(), body.get("reportId"), body.get("chatId"));
    }

    @PostMapping("/admin/report/resolve")
    public ResponseEntity<ApiResponseDto> postResolve(@AuthenticationPrincipal CustomUserDetails user,
                                                      @RequestBody ChatReportResolveDto resolveDto){
        if(!"ADMIN".equals(user.getAuthorities().getFirst().getAuthority())) throw new AccessDeniedException("허용되지 않은 접근입니다.");
        return chatS.resolveReport(user.getMemberId(), resolveDto);
    }

}
