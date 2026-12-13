package com.apimonitor.auth;

import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

@Component
public class GuestRateLimiter {

    private static final Logger log = LoggerFactory.getLogger(GuestRateLimiter.class);
    private static final int MAX_PER_WINDOW = 10;
    private static final Duration WINDOW = Duration.ofHours(1);

    private final StringRedisTemplate redis;

    public GuestRateLimiter(StringRedisTemplate redis) {
        this.redis = redis;
    }

    public boolean allow(String clientIp) {
        String key = "guest:ip:" + clientIp;
        try {
            redis.opsForValue().setIfAbsent(key, "0", WINDOW);   // starts the window, only if there isn't one
            Long count = redis.opsForValue().increment(key);
            return count != null && count <= MAX_PER_WINDOW;
        } catch (RuntimeException e) {
            log.warn("Redis unavailable, allowing guest login", e);
            return true;
        }
    }
}