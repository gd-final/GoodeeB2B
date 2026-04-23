package com.goodee.b2b.config;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.dataformat.xml.XmlMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.http.converter.StringHttpMessageConverter;
import org.springframework.web.client.RestTemplate;

import java.nio.charset.StandardCharsets;

@Configuration
public class XmlConfig {

    @Bean
    public RestTemplate restTemplate() {
        RestTemplate restTemplate = new RestTemplate();
        restTemplate.getMessageConverters()
                .add(0, new StringHttpMessageConverter(StandardCharsets.UTF_8));
        return restTemplate;
    }

    @Bean
    public XmlMapper xmlMapper() {
        XmlMapper mapper = new XmlMapper(); // Java 객체로 변환하는 데 사용되는 XmlMapper 빈을 생성
        // DTO에 없는 필드가 있어도 예외가 발생하지 않도록 설정
        mapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
        return mapper;
    }


    @Bean
    @Primary    // 기본 ObjectMapper는 JSON용으로 -> 지정 안하면 xml도 ObjectMapper로 처리하려고 해서 오류 발생
    public ObjectMapper objectMapper() {
        ObjectMapper mapper = new ObjectMapper();

        // 1. Java 8 날짜/시간 모듈 등록 (핵심 해결책)
        mapper.registerModule(new JavaTimeModule());

        // 2. (선택 사항) 날짜를 배열[2026, 4, 4]이 아닌 문자열"2026-04-04..."로 나오게 설정
        mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

        return mapper;
    }



}