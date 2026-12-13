package com.apimonitor.check;

import com.apimonitor.auth.CurrentUser;
import com.apimonitor.monitor.MonitorService;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class CheckResultController {

    private final CheckResultRepository repository;
    private final MonitorService monitors;

    public CheckResultController(CheckResultRepository repository, MonitorService monitors) {
        this.repository = repository;
        this.monitors = monitors;
    }

    @GetMapping("/api/monitors/{id}/results")
    public List<CheckResultResponse> latest(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        monitors.findById(id, CurrentUser.id(jwt));   // 404 unless the monitor is yours
        return repository.findTop100ByMonitorIdOrderByCheckedAtDesc(id).stream()
                .map(CheckResultResponse::from).toList();
    }
}