package com.goodee.b2b.utils;

import com.goodee.b2b.utils.notification.NotificationResponseDto;
import com.goodee.b2b.utils.notification.NotificationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/test/notice")
public class TestNotificationController {

    @Autowired
    private NotificationService notificationS;

    @PostMapping("/send")
    public ResponseEntity<ApiResponseDto> sendTest(@RequestParam String targetUser,
                                                   @RequestBody NotificationResponseDto responseDto){
        notificationS.notifyUser(responseDto);
        return ResponseEntity.ok(ApiResponseDto.builder().success(true).message("메세지 전송 완료").build());
    }

    // 전체 사용자에게 브로드캐스트 테스트
    @PostMapping("/broadcast")
    public ResponseEntity<ApiResponseDto> broadcastTest(@RequestBody NotificationResponseDto dto) {
        notificationS.broadcast(dto);
        return ResponseEntity.ok(ApiResponseDto.builder().success(true).message("브로드캐스트 완료").build());
    }
}

