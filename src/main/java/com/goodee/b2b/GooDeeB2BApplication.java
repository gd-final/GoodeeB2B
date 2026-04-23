package com.goodee.b2b;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableJpaAuditing
@EnableScheduling
public class GooDeeB2BApplication {

    public static void main(String[] args) {
        SpringApplication.run(GooDeeB2BApplication.class, args);
    }

}
