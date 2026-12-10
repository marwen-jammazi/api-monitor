package com.apimonitor.incident;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class IncidentController {

    private final IncidentRepository repository;

    public IncidentController(IncidentRepository repository) {
        this.repository = repository;
    }

    @GetMapping("/api/monitors/{id}/incidents")
    public List<IncidentResponse> list(@PathVariable Long id) {
        return repository.findByMonitorIdOrderByStartedAtDesc(id).stream()
                .map(IncidentResponse::from).toList();
    }
}