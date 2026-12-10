package com.apimonitor.check;

import com.apimonitor.monitor.Monitor;
import jakarta.annotation.PreDestroy;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "app.scheduler.enabled", havingValue = "true", matchIfMissing = true)
public class CheckScheduler {

    private static final Logger log = LoggerFactory.getLogger(CheckScheduler.class);

    private final CheckService checkService;
    private final ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();

    public CheckScheduler(CheckService checkService) {
        this.checkService = checkService;
    }

    @Scheduled(fixedDelay = 5000)
    public void tick() {
        List<Monitor> due = checkService.claimDueMonitors();
        for (Monitor monitor : due) {
            executor.submit(() -> {
                try {
                    checkService.runCheck(monitor);
                } catch (Exception e) {
                    log.error("Check failed for monitor {}", monitor.getId(), e);
                }
            });
        }
    }

    @PreDestroy
    void shutdown() {
        executor.shutdown();
    }
}