package com.goodee.b2b.auth;

import com.goodee.b2b.security.CustomUserDetails;
import com.goodee.b2b.utils.ApiResponseDto;
import com.goodee.b2b.member.Member;
import com.goodee.b2b.member.MemberSignupRequestDto;
import com.goodee.b2b.sms.JavaMailService;
import com.goodee.b2b.member.MemberService;
import com.goodee.b2b.sms.MessageRequestDto;
import com.goodee.b2b.sms.MessageService;
import com.goodee.b2b.utils.exception.exs.AccessDeniedException;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.repository.query.Param;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import reactor.core.publisher.Mono;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/auth")
public class ApiAuthController {

    private final AuthService authS;
    private final JavaMailService mailS;
    private final MessageService messageS;
    private final MemberService memberS;

    private final StringRedisTemplate redisTemplate;


    @PostMapping("/biz/no")
    public ResponseEntity<ApiResponseDto> postBizNo(@RequestBody BizInfoRequestDto bizInfo){
        ApiResponseDto dto = ApiResponseDto.builder()
                .success(false).message("올바른 형식의 사업자 번호가 아닙니다.").build();
        if(!authS.validBizNo(bizInfo)){
            log.info("bizInfo: {}", bizInfo);
            return ResponseEntity.badRequest().body(dto);
        }
        if(memberS.isDuplicatedBizNo(bizInfo.getBNo())){
            dto.setMessage("이미 계정이 존재하는 사업자입니다.");
            return ResponseEntity.status(409).body(dto);
        }

        return authS.bizStatusCheck(bizInfo.getBNo());
    }

    @PostMapping("/biz/detail")
    public ResponseEntity<ApiResponseDto> postBizDetail(@RequestBody BizInfoRequestDto bizInfo){
        ApiResponseDto dto = ApiResponseDto.builder()
                .success(false).message("올바른 형식의 사업자 번호가 아닙니다.").build();
        if(!authS.validBizNo(bizInfo)){
            return ResponseEntity.badRequest().body(dto);
        }
        return authS.bizDetailCheck(bizInfo);
    }

    @PostMapping("/valid/biz/no")
    public ResponseEntity<ApiResponseDto> postValidBizNo(@RequestBody BizInfoRequestDto bizInfo){

        ApiResponseDto dto = ApiResponseDto.builder()
                .success(false).message("올바른 형식의 사업자 번호가 아닙니다.").build();
        if(!authS.validBizNo(bizInfo)){
            return ResponseEntity.badRequest().body(dto);
        }
        if(!memberS.isDuplicatedBizNo(bizInfo.getBNo())){
            dto.setMessage("가입된 사업자번호가 아닙니다.");
            return ResponseEntity.status(404).body(dto);
        }
        dto.setSuccess(true);
        dto.setMessage("회원 가입된 사업자번호입니다.");
        return ResponseEntity.ok(dto);
    }

    @PostMapping("/find/id")
    public ResponseEntity<ApiResponseDto> postFindId(@RequestBody BizInfoRequestDto bizInfo){
        ApiResponseDto dto = ApiResponseDto.builder()
                .success(false).message("올바른 형식의 사업자 번호가 아닙니다.").build();
        if(!authS.validBizNo(bizInfo)){
            return ResponseEntity.badRequest().body(dto);
        }

        Member member = memberS.findByBizNo(bizInfo.getBNo()).orElse(null);
        if(member == null){
            dto.setMessage("가입된 사업자번호와 일치하는 계정이 없습니다.");
            return ResponseEntity.status(404).body(dto);
        }

        // 3. 성공 응답 생성 (Map 대신 전용 DTO/Record 사용)
        record MemberIdInfo(
                String email,
                String bizName,
                String created
        ) {}
        MemberIdInfo info = new MemberIdInfo(
                member.getEmail(),
                member.getBizName(),
                member.getCreated() != null ? member.getCreated().toLocalDate().toString() : null
        );
        dto.setSuccess(true);
        dto.setMessage("정상 조회되었습니다.");
        dto.setData(info);
        return ResponseEntity.ok(dto);
    }

    @GetMapping("/valid/id")
    public ResponseEntity<ApiResponseDto> getValidId(@RequestParam(name = "id") String email){
        ApiResponseDto dto = ApiResponseDto.builder()
                .success(false).message("이미 존재하는 아이디입니다.").build();
        if(memberS.isDuplicatedEmail(email)) return ResponseEntity.status(409).body(dto);

        dto.setSuccess(true);
        dto.setMessage("가입 가능한 아이디입니다.");
        return ResponseEntity.ok(dto);
    }

    @PostMapping("/valid/message")
    public Mono<ResponseEntity<ApiResponseDto>> postValidMessage(@RequestBody Map<String, String> body){

        String to = body.get("phone");
        String name = body.get("managerName");

        try{
            redisTemplate.opsForValue().set(to+"_"+name, "connectionTest");
            redisTemplate.expire(to+"_"+name, 3, TimeUnit.SECONDS);
        }
        catch (Exception e){
            return Mono.just(ResponseEntity.status(500).body(ApiResponseDto.builder().success(false).message("인증번호를 보낼 수 있는 서버 환경이 아닙니다. 잠시 후 다시 시도해주세요").build()));
        }

        // 4자리 랜덤 코드 생성 (Random보다 SecureRandom 권장)
        String code = String.format("%04d", new Random().nextInt(10000));

        ApiResponseDto response = ApiResponseDto.builder().success(true).message("인증번호가 발송되었습니다.").build();
        MessageRequestDto dto = MessageRequestDto.builder()
                .to(to)
                .text("GoodeeB2B 회원가입 인증번호는 ["+code+"] 입니다.")
                .build();
        return messageS.sendMessage(dto)
                .map(result -> {
                    redisTemplate.opsForValue().set(to+"_"+name, code);
                    redisTemplate.expire(to+"_"+name, 5, TimeUnit.MINUTES);
                    return ResponseEntity.ok(response);
                })
                .onErrorResume(e -> {
                    log.error("메세지 발송 실패: ", e);
                    response.setSuccess(false);
                    response.setMessage("인증번호 발송에 실패했습니다.");
                    return Mono.just(ResponseEntity.status(500).body(response));
                });
    }

    @GetMapping("/verify/phone")
    public ResponseEntity<ApiResponseDto> getPhoneCode(@RequestParam(name = "phone") String phone,
                                                       @RequestParam(name = "name") String name,
                                                       @RequestParam(name = "code") String code){
        if(code == null || code.isBlank()) throw new AccessDeniedException("잘못된 요청입니다.");

        String verifyCode = redisTemplate.opsForValue().get(phone + "_" + name);
        if(verifyCode == null) throw new EntityNotFoundException("인증번호가 만료되었거나 존재하지 않습니다.");
        if(!code.equals(verifyCode)) throw new AccessDeniedException("인증번호가 일치하지 않습니다.");
        return ResponseEntity.ok(ApiResponseDto.builder().success(true).message("성공적으로 인증되었습니다.").build());
    }

    @PostMapping(value = "/signup", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponseDto> postSignup(
            @RequestPart("requestDto") MemberSignupRequestDto requestDto,
            @RequestPart(value = "files", required = false) List<MultipartFile> files
    ){
        return memberS.createMember(requestDto, files);
    }

    @PostMapping("/resend/verify/email")
    public ResponseEntity<ApiResponseDto> postResendVerifyEmail(@RequestBody Map<String, String> body){

        String email = body.get("email");

        return memberS.sendVerifyEmail(email);
    }

    @PostMapping("/find/email")
    public ResponseEntity<ApiResponseDto> postExistEmail(@RequestBody Map<String, String> body){

        String email = body.get("email");
        ApiResponseDto dto = ApiResponseDto.builder().success(true).message("가입된 계정이 확인되었습니다.").build();
        if(memberS.isDuplicatedEmail(email)) return ResponseEntity.ok(dto);

        dto.setSuccess(false);
        dto.setMessage("가입된 이메일 주소를 찾을 수 없습니다.");
        return ResponseEntity.status(404).body(dto);
    }

    @PostMapping("/email/biz/match")
    public ResponseEntity<ApiResponseDto> postEmailBizNo(@RequestBody Map<String, String> body){
        String email = body.get("email");
        String bizNo = body.get("b_no");

        ApiResponseDto dto = ApiResponseDto.builder().success(false).message("입력한 이메일의 계정이 존재하지 않습니다.").build();
        Member member = memberS.findByEmail(email).orElseThrow(() -> null);
        if(member == null) return ResponseEntity.status(404).body(dto);

        dto.setMessage("해당 이메일로 가입한 사업자 번호와 일치하지 않습니다.");
        if(!member.getBizNo().equals(bizNo)) return ResponseEntity.status(400).body(dto);

        dto.setSuccess(true);
        dto.setMessage("사업자등록번호가 확인되었습니다.");
        return ResponseEntity.ok(dto);
    }

    @PostMapping("/email/code")
    public Mono<ResponseEntity<ApiResponseDto>> postSendCode(@AuthenticationPrincipal CustomUserDetails user,
                                                             @RequestBody Map<String, String> body){
        String email = body.get("email");
        String userEmail = user.getUsername();
        if(!userEmail.equals(email)) throw new AccessDeniedException("잘못 된 이메일에 대한 인증 요청입니다.");

        try{
            redisTemplate.opsForValue().set(email+"_"+userEmail, "connectionTest");
            redisTemplate.expire(email+"_"+userEmail, 3, TimeUnit.SECONDS);
        }
        catch (Exception e){
            return Mono.just(ResponseEntity.status(500).body(ApiResponseDto.builder().success(false).message("인증번호를 보낼 수 있는 서버 환경이 아닙니다. 잠시 후 다시 시도해주세요").build()));
        }

        // 6자리 랜덤 코드 생성 (Random보다 SecureRandom 권장)
        String code = String.format("%06d", new Random().nextInt(1000000));

        // CompletableFuture를 Mono로 변환하여 비동기 흐름 결합
        return Mono.fromFuture(() -> mailS.sendCodeMail(email, "[Goodee B2B] 인증 코드를 입력해주세요.", code))
                .map(result -> {
                    if (result) {
                        String key = email+"_"+code;
                        redisTemplate.opsForValue().set(key, code);
                        redisTemplate.expire(key, 5, TimeUnit.MINUTES);
                        // 성공 시 응답
                        return ResponseEntity.ok(ApiResponseDto.builder()
                                .success(true)
                                .message("인증 코드가 발송되었습니다.")
                                .build());
                    } else {
                        // 실패 시 500 에러 또는 적절한 상태 코드 반환
                        return ResponseEntity.status(500)
                                .body(ApiResponseDto.builder()
                                        .success(false)
                                        .message("메일 발송에 실패했습니다. 다시 시도해주세요.")
                                        .build());
                    }
                })
                .doOnError(ex -> log.error("메일 발송 중 예외 발생: {}", ex.getMessage()))
                // 예외 발생 시에도 클라이언트에게 실패 응답을 주고 싶을 때
                .onErrorReturn(ResponseEntity.status(500)
                        .body(ApiResponseDto.builder()
                                .success(false)
                                .message("메일 서버 연결 중 오류가 발생했습니다.")
                                .build()));
    }

    @GetMapping("/email/verify/code")
    public ResponseEntity<ApiResponseDto> postVerifyEmailCode(@AuthenticationPrincipal CustomUserDetails user,
                                                              @RequestParam("code") String code){

        String email = user.getUsername();
        if(code == null || code.isBlank()) throw new AccessDeniedException("잘못된 요청입니다.");

        String verifyCode = redisTemplate.opsForValue().get(email + "_" + code);
        if(verifyCode == null) throw new EntityNotFoundException("인증번호가 만료되었거나 존재하지 않습니다.");
        if(!code.equals(verifyCode)) throw new AccessDeniedException("인증번호가 일치하지 않습니다.");
        return ResponseEntity.ok(ApiResponseDto.builder().success(true).message("성공적으로 인증되었습니다.").build());

    }

    @PostMapping("/change/password")
    public ResponseEntity<ApiResponseDto> postChangePassword(@RequestBody Map<String, String> body){
        String email = body.get("email");
        String password = body.get("newPassword");

        return memberS.changePassword(email, password);
    }
}
