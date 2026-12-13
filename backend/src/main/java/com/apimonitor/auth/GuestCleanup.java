package com.apimonitor.auth;

import java.time.Duration;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@ConditionalOnProperty(name = "app.scheduler.enabled", havingValue = "true", matchIfMissing = true)
public class GuestCleanup {

    private static final Logger log = LoggerFactory.getLogger(GuestCleanup.class);

    private final UserRepository users;

    public GuestCleanup(UserRepository users) {
        this.users = users;
    }

    @Scheduled(fixedDelay = 3_600_000, initialDelay = 60_000)
    @Transactional
    public void deleteExpiredGuests() {
        int deleted = users.deleteExpiredGuests(Instant.now().minus(Duration.ofHours(24)));
        if (deleted > 0) {
            log.info("Deleted {} expired guest accounts", deleted);
        }
    }
}