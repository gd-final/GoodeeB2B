package com.goodee.b2b.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;

@Configuration
public class WebClientConfig {

    @Bean
    public WebClient webClient(WebClient.Builder builder){
        return builder
                .codecs(configurer -> configurer.defaultCodecs().maxInMemorySize(2*1024*1024) )     // 2MB(필요 시 메모리 확장)
                .build();
    }
}
