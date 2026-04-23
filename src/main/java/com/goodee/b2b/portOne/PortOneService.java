package com.goodee.b2b.portOne;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

@Service
@RequiredArgsConstructor
public class PortOneService {

    @Value("${portone.api.secret-key}")
    private String apiSecretKey;

    private final WebClient webClient = WebClient.builder()
            .baseUrl("https://api.portone.io")
            .build();

    public PortOnePayment getPayment(String paymentId) {

        return webClient.get()
                .uri("/payments/{paymentId}", paymentId)
                .header("Authorization", "PortOne " + apiSecretKey)
                .retrieve()
                .bodyToMono(PortOnePayment.class)
                .block();
    }

    // 환불
    public PortOneRefundResponse cancelPayment(String paymentId,
                                               Integer amount,
                                               Integer currentCancellableAmount,
                                               String reason) {
        PortOneRefundCancelRequest request =
                new PortOneRefundCancelRequest(amount, currentCancellableAmount, reason);

        return webClient.post()
                .uri("/payments/{paymentId}/cancel", paymentId)
                .header("Authorization", "PortOne " + apiSecretKey)
                .bodyValue(request)
                .retrieve()
                .bodyToMono(PortOneRefundResponse.class)
                .block();
    }




}
