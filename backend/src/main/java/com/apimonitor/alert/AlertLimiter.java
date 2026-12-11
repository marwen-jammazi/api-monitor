package com.apimonitor.alert;

import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

@Component
public class AlertLimiter {

    private static final Logger log = LoggerFactory.getLogger(AlertLimiter.class);
    private static final Duration COOLDOWN = Duration.ofMinutes(15);

    private final StringRedisTemplate redis;

    public AlertLimiter(StringRedisTemplate redis) {
        this.redis = redis;
    }

    /** True for the first "down" alert in a 15 minute window, false for the rest. */
    public boolean shouldSendDown(Long monitorId) {
        try {
            Boolean first = redis.opsForValue()
                    .setIfAbsent("alert:cooldown:" + monitorId, "1", COOLDOWN);
            if (Boolean.TRUE.equals(first)) {
                redis.opsForValue().set("alert:open:" + monitorId, "1", Duration.ofDays(7));
                return true;
            }
            return false;
        } catch (RuntimeException e) {
            log.warn("Redis unavailable, sending the alert anyway", e);
            return true;
        }
    }

    /** True only if we actually sent a "down" alert that this recovery closes. */
    public boolean shouldSendRecovery(Long monitorId) {
        try {
            return Boolean.TRUE.equals(redis.delete("alert:open:" + monitorId));
        } catch (RuntimeException e) {
            log.warn("Redis unavailable, sending the alert anyway", e);
            return true;
        }
    }
}