package com.goodee.b2b.utils.notification;

import com.goodee.b2b.security.CustomUserDetails;
import com.goodee.b2b.utils.ApiResponseDto;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/notice")
public class ApiNotificationController {

    private final NotificationService notificationS;

    @GetMapping("/my/count")
    public ResponseEntity<ApiResponseDto> getMyNotificationCount(@AuthenticationPrincipal CustomUserDetails user,
                                                                 HttpSession session){
        Integer count = (Integer) session.getAttribute("notificationCount");
        if(count != null) return ResponseEntity.ok(ApiResponseDto.builder().success(true).message("세션 값 조회").data(count).build());

        ResponseEntity<ApiResponseDto> myNotificationCount = notificationS.getMyNotificationCount(user.getMemberId());
        if (myNotificationCount.getBody() != null && myNotificationCount.getBody().getData() != null) {
            Object data = myNotificationCount.getBody().getData();

            if (data instanceof Number number) {
                session.setAttribute("notificationCount", number.intValue());
            } else {
                try {
                    session.setAttribute("notificationCount", Integer.parseInt(data.toString()));
                } catch (NumberFormatException e) {
                    // 숫자 변환 실패 시 세션 저장 안 함
                }
            }
        }
        return myNotificationCount;
    }

    @PostMapping("/my/count")
    public ResponseEntity<ApiResponseDto> postMyCount(HttpSession session){
        Integer count = (Integer) session.getAttribute("notificationCount");
        if(count == null) return ResponseEntity.ok(ApiResponseDto.builder().success(true).message("세션에 값이 없음").build());
        count++;
        session.setAttribute("notificationCount", count);
        return ResponseEntity.ok(ApiResponseDto.builder().success(true).message("세션 최신화 완료").data(count).build());
    }

    @GetMapping("/my/list")
    public ResponseEntity<ApiResponseDto> getMyNotificationList(@AuthenticationPrincipal CustomUserDetails user,
                                                                @PageableDefault(size = 10)Pageable pageable){
        return notificationS.getMyNotification(user.getMemberId(), pageable);
    }

    @PostMapping("/user")
    public ResponseEntity<ApiResponseDto> postUser(@RequestBody NotificationResponseDto dto){
        notificationS.notifyUser(dto);
        return ResponseEntity.ok(ApiResponseDto.builder().success(true).message("개별 알림 전송 완료").build());
    }

    @PostMapping("/boradcast")
    public ResponseEntity<ApiResponseDto> postBroadcast(@RequestBody NotificationResponseDto dto){

        notificationS.broadcast(dto);
        return ResponseEntity.ok(ApiResponseDto.builder().success(true).message("브로드캐스트 완료").build());
    }

    @PostMapping("/read/target")
    public ResponseEntity<ApiResponseDto> postReadTarget(@AuthenticationPrincipal CustomUserDetails user,
                                                         @RequestBody NotificationStatusRequestDto requestDto,
                                                         HttpSession session){
        Integer count = (Integer) session.getAttribute("notificationCount");
        if(count != null){
            count--;
            session.setAttribute("notificationCount", count);
        }
        return notificationS.setReadNotification(user.getUsername(), requestDto);
    }

    @PostMapping("/delete/target")
    public ResponseEntity<ApiResponseDto> postDeleteTarget(@AuthenticationPrincipal CustomUserDetails user,
                                                           @RequestBody NotificationStatusRequestDto requestDto,
                                                           HttpSession session){
        Integer count = (Integer) session.getAttribute("notificationCount");
        if(count != null){
            count--;
            session.setAttribute("notificationCount", count);
        }
        return notificationS.setDeleteNotification(user.getUsername(), requestDto);
    }

    @PostMapping("/read/all")
    public ResponseEntity<ApiResponseDto> postReadAll(@AuthenticationPrincipal CustomUserDetails user,
                                                      @RequestBody NotificationStatusRequestDto requestDto,
                                                      HttpSession session){
        Integer count = (Integer) session.getAttribute("notificationCount");
        if(count != null){
            count = 0;
            session.setAttribute("notificationCount", count);
        }
        return notificationS.setReadAll(user.getMemberId());
    }

    @PostMapping("/delete/all")
    public ResponseEntity<ApiResponseDto> postDeleteAll(@AuthenticationPrincipal CustomUserDetails user,
                                                        @RequestBody NotificationStatusRequestDto requestDto,
                                                        HttpSession session){
        Integer count = (Integer) session.getAttribute("notificationCount");
        if(count != null){
            count = 0;
            session.setAttribute("notificationCount", count);
        }
        return notificationS.setDeleteAll(user.getMemberId());
    }

}
