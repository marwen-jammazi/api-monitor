package com.apimonitor.check;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class CheckResultController {

    private final CheckResultRepository repository;

    public CheckResultController(CheckResultRepository repository) {
        this.repository = repository;
    }

    @GetMapping("/api/monitors/{id}/results")
    public List<CheckResultResponse> latest(@PathVariable Long id) {
        return repository.findTop100ByMonitorIdOrderByCheckedAtDesc(id).stream()
                .map(CheckResultResponse::from).toList();
    }
}