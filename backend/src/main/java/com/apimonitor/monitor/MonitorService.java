package com.apimonitor.monitor;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class MonitorService {

    private final MonitorRepository repository;
    private final UrlGuard urlGuard;

    public MonitorService(MonitorRepository repository, UrlGuard urlGuard) {
        this.repository = repository;
        this.urlGuard = urlGuard;
    }

    public List<Monitor> findAll() {
        return repository.findAll();
    }

    public Monitor findById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Monitor not found"));
    }

    // new monitors always start active
    public Monitor create(MonitorRequest request) {
        validate(request);
        Monitor monitor = new Monitor(request.name(), request.url().trim(), request.intervalSeconds());
        monitor.setAlertTargets(blankToNull(request.alertEmail()), blankToNull(request.alertWebhookUrl()));
        return repository.save(monitor);
    }

    @Transactional
    public Monitor update(Long id, MonitorRequest request) {
        validate(request);
        Monitor monitor = findById(id);
        monitor.update(request.name(), request.url().trim(), request.intervalSeconds(), request.active());
        monitor.setAlertTargets(blankToNull(request.alertEmail()), blankToNull(request.alertWebhookUrl()));
        return monitor; // saved automatically when the transaction ends
    }

    public void delete(Long id) {
        repository.delete(findById(id));
    }

    private void validate(MonitorRequest request) {
        urlGuard.validate(request.url());
        String webhook = blankToNull(request.alertWebhookUrl());
        if (webhook != null) {
            urlGuard.validate(webhook);   // we will call this URL later, so it needs the same protection
        }
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}