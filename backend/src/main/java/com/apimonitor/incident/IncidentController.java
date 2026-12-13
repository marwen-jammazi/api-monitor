package com.apimonitor.incident;

import com.apimonitor.auth.CurrentUser;
import com.apimonitor.monitor.MonitorService;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class IncidentController {

    private final IncidentRepository repository;
    private final MonitorService monitors;

    public IncidentController(IncidentRepository repository, MonitorService monitors) {
        this.repository = repository;
        this.monitors = monitors;
    }

    @GetMapping("/api/monitors/{id}/incidents")
    public List<IncidentResponse> list(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        monitors.findById(id, CurrentUser.id(jwt));   // 404 unless the monitor is yours
        return repository.findByMonitorIdOrderByStartedAtDesc(id).stream()
                .map(IncidentResponse::from).toList();
    }
}