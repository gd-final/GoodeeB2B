package com.goodee.b2b.mypage;

import com.goodee.b2b.member.MemberSignupRequestDto;
import com.goodee.b2b.utils.ApiResponseDto;
import com.goodee.b2b.member.MemberService;
import com.goodee.b2b.security.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequiredArgsConstructor
@Slf4j
@RequestMapping("/api/mypage")
public class ApiMypageController {

    private final MemberService memberS;

    @GetMapping("/child")
    public ResponseEntity<ApiResponseDto> getChilds(@AuthenticationPrincipal CustomUserDetails user){
        return memberS.getChildApi(user.getUsername());
    }

}


