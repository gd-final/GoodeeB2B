package com.goodee.b2b.config;

import com.querydsl.jpa.impl.JPAQueryFactory;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@RequiredArgsConstructor
public class QueryDslConfig {
    // 참고: 스프링 부트 환경에서는 EntityManager가 자동으로 빈 등록되므로,
    // @PersistenceContext 대신 생성자 주입(Lombok)을 사용할 수 있음
//    @PersistenceContext // 영속성 컨텍스트를 주입한다는 의미(JPA 표준 방식)
    private final EntityManager entityManager;

    @Bean
    public JPAQueryFactory jpaQueryFactory() {
        return new JPAQueryFactory(entityManager);
    }
}