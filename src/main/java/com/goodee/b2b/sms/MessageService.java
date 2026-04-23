package com.goodee.b2b.sms;

import com.goodee.b2b.config.SolapiConfig;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;

@Service
public class MessageService {

    private final String solapiApiKey;
    private final String solapiApiSecret;
    private final String solapiBizApiBase;
    private final WebClient webClient;

    // RequiredArgs 안쓰고 직접 주입하는 이유: WebClient baseUrl 빌드 시 @Value publicBizApiBase에 아직 값이 없었음
    // 생성자 주입을 통해 @Value가 확실히 담긴 후 WebClient를 빌드합니다.
    public MessageService(
            @Value("${solapi.api.key}") String solapiApiKey,
            @Value("${solapi.api.secret}") String solapiApiSecret,
            @Value("${solapi.base.url}") String solapiBizApiBase,
            WebClient.Builder webClientBuilder) {

        this.solapiApiKey = solapiApiKey;
        this.solapiApiSecret = solapiApiSecret;
        this.solapiBizApiBase = solapiBizApiBase;
        // 생성자 시점에서 baseUrl을 설정하므로 안전합니다.
        this.webClient = webClientBuilder
                .baseUrl(solapiBizApiBase)
                .build();
    }

    public Mono<String> sendMessage(MessageRequestDto msg) {

        Map<String, List<MessageRequestDto>> body = Map.of("messages", List.of(msg));
        String authHeader = null;
        try {
            authHeader = SolapiConfig.createAuthHeader(solapiApiKey, solapiApiSecret);
        } catch (Exception e) {
            return Mono.error(e);
        }

        return  webClient.post()
                .header("Authorization", authHeader)
                .header("Content-Type", "application/json")
                .bodyValue(body)
                .retrieve()
                // 에러 발생 시 처리 (예: 400, 500 에러 등)
                .onStatus(status -> status.isError(), response ->
                        response.bodyToMono(String.class).flatMap(result ->
                                Mono.error(new RuntimeException("API 에러: " + result)))
                )
                .bodyToMono(String.class);

    }
}
