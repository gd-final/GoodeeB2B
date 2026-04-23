package com.goodee.b2b.auth;

import com.goodee.b2b.utils.ApiResponseDto;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.List;

@Service
public class AuthService {

    private final String publicApiKey;
    private final String publicBizApiBase;
    private final WebClient webClient;

    // RequiredArgs 안쓰고 직접 주입하는 이유: WebClient baseUrl 빌드 시 @Value publicBizApiBase에 아직 값이 없었음
    // 생성자 주입을 통해 @Value가 확실히 담긴 후 WebClient를 빌드합니다.
    public AuthService(
            @Value("${public.api.key}") String publicApiKey,
            @Value("${public.api.bizNoUrl}") String publicBizApiBase,
            WebClient.Builder webClientBuilder) {

        this.publicApiKey = publicApiKey;
        this.publicBizApiBase = publicBizApiBase;
        // 생성자 시점에서 baseUrl을 설정하므로 안전합니다.
        this.webClient = webClientBuilder
                .baseUrl(publicBizApiBase)
                .build();
    }

    public boolean validBizNo(BizInfoRequestDto dto){
        if(dto == null || dto.getBNo() == null || "".equals(dto.getBNo().trim())){
            return false;
        }
        return true;
    }

    public ResponseEntity<ApiResponseDto> bizStatusCheck(String bNo) {
        // 데이터 구조 정의 (필드명 b_no 주의)
        record Body(List<String> b_no) {
        }
        Body body = new Body(List.of(bNo));

        BizStatusResponseDto response = webClient.post()
                .uri(uriBuilder -> uriBuilder
                        .path("/status")
                        .queryParam("serviceKey", publicApiKey)
                        .build())
                .bodyValue(body)
                .retrieve()
                .bodyToMono(BizStatusResponseDto.class)
                .block(); // 주의: WebFlux 환경이라면 block() 대신 return Mono

        ApiResponseDto dto = ApiResponseDto.builder()
                .success(false).message("올바른 사업자 번호가 아닙니다.").build();
        if(response == null || !"OK".equals(response.getStatusCode()) || "국세청에 등록되지 않은 사업자등록번호입니다.".equals(response.getData().getFirst().getTaxType())){
            return ResponseEntity.badRequest().body(dto);
        }
        if(!"계속사업자".equals(response.getData().get(0).getBStt())){
            dto.setMessage("계속사업자만 가입할 수 있습니다.");
            return ResponseEntity.status(403).body(dto);
        }
        dto.setSuccess(true);
        dto.setMessage("정상 인증되었습니다.");
        return ResponseEntity.ok().body(dto);
    }

    public ResponseEntity<ApiResponseDto> bizDetailCheck(BizInfoRequestDto dto) {
        record Body(List<BizInfoRequestDto> businesses) {
        }
        Body body = new Body(List.of(dto));

        BizDetailResponseDto response = webClient.post()
                .uri(uriBuilder -> uriBuilder
                        .path("/validate")
                        .queryParam("serviceKey", publicApiKey)
                        .build())
                .bodyValue(body)
                .retrieve()
                .bodyToMono(BizDetailResponseDto.class)
                .block(); // 주의: WebFlux 환경이라면 block() 대신 return Mono

        ApiResponseDto result = ApiResponseDto.builder()
                .success(false).message("일치하는 사업자가 존재하지 않습니다.").build();
        if("02".equals(response.getData().getFirst().getValid())){
            return ResponseEntity.status(404).body(result);
        }
        result.setSuccess(true);
        result.setMessage("정상 인증되었습니다.");
        return ResponseEntity.ok(result);
    }

}