package com.icanon.backend.redis.components;

import lombok.AllArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

@Component
@AllArgsConstructor
public class RedisConnectionTest implements CommandLineRunner {

    private final Logger logger = LoggerFactory.getLogger(RedisConnectionTest.class);
    private StringRedisTemplate redisTemplate;

    @Override
    public void run(String... args) {
        try {
            redisTemplate.opsForValue().set("test-key", "hello");
            String value = redisTemplate.opsForValue().get("test-key");

            logger.info("Redis connected! Value: {}", value);
        } catch (Exception e) {
            logger.error("Redis connection failed");
            e.printStackTrace();
        }
    }
}
