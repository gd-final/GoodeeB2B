package com.goodee.b2b.redis;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class RedisTestController {

    private final StringRedisTemplate redisTemplate;

    @GetMapping("/test/redis")
    public String testRedis() {
        String key = "redis:test";
        String value = "ok";

        redisTemplate.opsForValue().set(key, value);

        return redisTemplate.opsForValue().get(key);
    }
}