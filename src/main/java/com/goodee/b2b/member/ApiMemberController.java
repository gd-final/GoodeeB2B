package com.goodee.b2b.member;

import com.goodee.b2b.utils.ApiResponseDto;
import com.goodee.b2b.utils.exception.exs.DuplicatedException;
import com.goodee.b2b.utils.exception.exs.AccessDeniedException;
import com.goodee.b2b.security.CustomUserDetails;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/member")
public class ApiMemberController {

    private final MemberAccountService accountS;
    private final MemberService memberS;
    private final MemberDestinationService destS;
    private final MemberHistoryService historyS;
    private final SellerApplicationService sellerApplicationService;


    @PostMapping("/account")
    public ResponseEntity<ApiResponseDto> postAccount(@AuthenticationPrincipal CustomUserDetails user,
                                                      @RequestBody MemberAccountRequestDto requestDto){
        return accountS.createAccount(requestDto, user.getMemberId());
    }

    @GetMapping("/account")
    public ResponseEntity<List<MemberAccountResponseDto>> getAccount(@AuthenticationPrincipal CustomUserDetails user,
                                                                     Model model){
        Member member = memberS.findByEmail(user.getUsername()).orElseThrow(() -> new UsernameNotFoundException("User Not Found"));
        List<MemberAccountResponseDto> accounts = accountS.findByMember(member);

        return ResponseEntity.ok().body(accounts);

    }

    // 26.04.01 기준 현재 미사용
    @PostMapping("/account/delete")
    public ResponseEntity<ApiResponseDto> deleteAccount(@RequestBody Map<String, String> body,
                                                        @AuthenticationPrincipal CustomUserDetails user){
        String accountNumber = body.get("account");
        Member member = memberS.findByEmail(user.getUsername()).orElseThrow(() -> null);

        return accountS.deleteAccount(member, accountNumber);
    }

    // 26.04.01 기준 현재 미사용
    @PostMapping("/account/primary")
    public ResponseEntity<ApiResponseDto> primaryAccount(@RequestBody Map<String, String> body,
                                                         @AuthenticationPrincipal CustomUserDetails user){
        String accountNumber = body.get("account");
        Member member = memberS.findByEmail(user.getUsername()).orElseThrow(() -> null);

        return accountS.primaryAccount(member, accountNumber);
    }

    @GetMapping("/address")
    public ResponseEntity<ApiResponseDto> getAddress(@AuthenticationPrincipal CustomUserDetails user){
        Map<String, Object> result = new HashMap<>();
        Member member = memberS.findByEmail(user.getUsername()).orElseThrow(() -> new EntityNotFoundException("계정 정보를 확인할 수 없습니다."));
        List<MemberDestinationResponseDto> addresses = destS.findAllByMember(member);

        return ResponseEntity.ok().body(ApiResponseDto.builder()
                .success(true)
                .message("배송지 목록을 성공적으로 불러왔습니다.")
                .data(addresses)
                .build());
    }

    @PostMapping("/address")
    public ResponseEntity<ApiResponseDto> postAddress(@RequestBody MemberDestinationRequestDto dto,
                                                      @AuthenticationPrincipal CustomUserDetails user){
        return destS.createDestination(dto, user.getMemberId());
    }

    @PostMapping("/address/delete")
    public ResponseEntity<ApiResponseDto> deleteAddress(@RequestBody MemberDestinationRequestDto dto,
                                                             @AuthenticationPrincipal CustomUserDetails user){
        return destS.deleteAddress(user.getUsername(), dto);

    }

    @PostMapping("/address/primary")
    public ResponseEntity<ApiResponseDto> primaryAddress(@RequestBody MemberDestinationRequestDto dto,
                                                              @AuthenticationPrincipal CustomUserDetails user){

        return destS.primaryAddress(user.getUsername(), dto);
    }

    @PostMapping("/address/replace")
    public ResponseEntity<ApiResponseDto> replaceAddress(
            @AuthenticationPrincipal CustomUserDetails user,
            @RequestBody MemberDestinationRequestDto requestDto) {

        Member member = memberS.findByEmail(user.getUsername()).orElseThrow(() -> new EntityNotFoundException("계정 정보를 확인할 수 없습니다."));
        return destS.updateParentAddress(member, requestDto);
    }

    @PostMapping("/password/valid")
    public ResponseEntity<ApiResponseDto> passwordValid(@RequestBody Map<String, String> body,
                                                        @AuthenticationPrincipal CustomUserDetails user){
        String password = body.get("password");
        Member member = memberS.findByEmail(user.getUsername()).orElseThrow(() -> new EntityNotFoundException("계정 정보를 확인할 수 없습니다."));
        Map<String, Object> result = new HashMap<>();
        if(memberS.isEqualsPassword(member, password)) throw new DuplicatedException("현재 비밀번호를 변경 전 비밀번호로 설정할 수 없습니다.");

        return ResponseEntity.ok(ApiResponseDto.builder().success(true).message("비밀번호 변경이 정상적으로 완료되었습니다.").build());
    }

    @GetMapping("/child/logs")
    public ResponseEntity<ApiResponseDto> getAllChildLogs(@AuthenticationPrincipal CustomUserDetails user){
        return historyS.getHistories(memberS.getAllSimpleChilds(user.getMemberId()));
    }

    @PostMapping("child")
    public ResponseEntity<ApiResponseDto> postChild(@AuthenticationPrincipal CustomUserDetails user,
                                                    @RequestBody MemberChildSignupRequestDto signupDto){
        if(!user.getUsername().equals(signupDto.getParentsEmail())) throw new

                AccessDeniedException("요청 형식이 올바르지 않습니다.");
        if(user.getUsername().equals(signupDto.getEmail())) throw new DuplicatedException("같은 이메일로 자식 계정을 생성할 수 없습니다.");

        return memberS.createChild(user.getMemberId(), signupDto);
    }

    @PostMapping("/child/manage")
    public ResponseEntity<ApiResponseDto> patchChild(@AuthenticationPrincipal CustomUserDetails user,
                                                     @RequestBody MemberChildManageRequestDto manageDto){

        if(!user.getUsername().equals(manageDto.getParentsEmail())) throw new AccessDeniedException("요청 형식이 올바르지 않습니다.");

        return memberS.updateChild(user.getMemberId(), manageDto);
    }

    @PostMapping("/child/delete")
    public ResponseEntity<ApiResponseDto> deleteChild(@AuthenticationPrincipal CustomUserDetails user,
                                                      @RequestBody Map<String, String> body){
        String targetEmail = body.get("email");
        String parentsEmail = body.get("parentsEmail");
        if(!user.getUsername().equals(parentsEmail)) throw new AccessDeniedException("요청 형식이 올바르지 않습니다.");

        return memberS.deleteChild(user.getMemberId(), targetEmail);
    }

    @PostMapping(value = "/seller", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponseDto> postSignup(@AuthenticationPrincipal CustomUserDetails user,
                                                     @RequestPart("requestDto") MemberSellerApplyRequestDto requestDto,
                                                     @RequestPart(value = "images") List<MultipartFile> files){
        return sellerApplicationService.applySellerAuth(user.getMemberId(), requestDto, files);
    }

    @GetMapping("/seller/status")
    public ResponseEntity<ApiResponseDto> getSellerApplicationStatus(@AuthenticationPrincipal CustomUserDetails user) {
        DeciedSellerResponseDto result = sellerApplicationService.getMyApply(user.getMemberId());

        return ResponseEntity.ok(ApiResponseDto.builder()
                .success(true)
                .message("판매자 신청 상태를 조회했습니다.")
                .data(result)
                .build());
    }

    @GetMapping("/seller/current")
    public ResponseEntity<ApiResponseDto> getCurrentSellerApplication(@AuthenticationPrincipal CustomUserDetails user) {
        DeciedSellerResponseDto result = sellerApplicationService.getMyCurrentApply(user.getMemberId());

        if (!result.isApplied()) {
            return ResponseEntity.ok(ApiResponseDto.builder()
                    .success(true)
                    .message("신청 이력이 없습니다.")
                    .data(result)
                    .build());
        }

        return ResponseEntity.ok(ApiResponseDto.builder()
                .success(true)
                .message("현재 판매자 신청 정보를 조회했습니다.")
                .data(result)
                .build());
    }

    @GetMapping("/seller/history")
    public ResponseEntity<ApiResponseDto> getSellerApplicationHistory(@AuthenticationPrincipal CustomUserDetails user) {
        List<DeciedSellerResponseDto> history = sellerApplicationService.getMyApplyHistory(user.getMemberId());

        return ResponseEntity.ok(ApiResponseDto.builder()
                .success(true)
                .message("판매자 신청 이력을 조회했습니다.")
                .data(history)
                .build());
    }






    @GetMapping("/logs")
    public ResponseEntity<ApiResponseDto> getLogs(@AuthenticationPrincipal CustomUserDetails user,
                                                  @RequestParam(name = "page") int page,
                                                  @RequestParam(name = "size") int size){
        return historyS.getHistory(user.getMemberId(), page, size);
    }

}
