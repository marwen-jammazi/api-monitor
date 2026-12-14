package com.apimonitor.stats;

import com.apimonitor.auth.CurrentUser;
import com.apimonitor.monitor.MonitorService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class StatsController {

    private final StatsService stats;
    private final MonitorService monitors;

    public StatsController(StatsService stats, MonitorService monitors) {
        this.stats = stats;
        this.monitors = monitors;
    }

    @GetMapping("/api/monitors/{id}/stats")
    public StatsResponse stats(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
                               @RequestParam(defaultValue = "24h") String range) {
        monitors.findById(id, CurrentUser.id(jwt));   // 404 unless the monitor is yours
        return stats.stats(id, range);
    }
}