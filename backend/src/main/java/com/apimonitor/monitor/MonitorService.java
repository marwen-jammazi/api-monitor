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

    public List<Monitor> findAll(Long userId) {
        return repository.findByUserIdOrderByIdAsc(userId);
    }

    // someone else's monitor gives 404, same as one that doesn't exist, so IDs can't be probed
    public Monitor findById(Long id, Long userId) {
        return repository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Monitor not found"));
    }

    // new monitors always start active
    public Monitor create(Long userId, MonitorRequest request) {
        validate(request);
        Monitor monitor = new Monitor(userId, request.name(), request.url().trim(), request.intervalSeconds());
        monitor.setAlertTargets(blankToNull(request.alertEmail()), blankToNull(request.alertWebhookUrl()));
        return repository.save(monitor);
    }

    @Transactional
    public Monitor update(Long userId, Long id, MonitorRequest request) {
        validate(request);
        Monitor monitor = findById(id, userId);
        monitor.update(request.name(), request.url().trim(), request.intervalSeconds(), request.active());
        monitor.setAlertTargets(blankToNull(request.alertEmail()), blankToNull(request.alertWebhookUrl()));
        return monitor; // saved automatically when the transaction ends
    }

    public void delete(Long userId, Long id) {
        repository.delete(findById(id, userId));
    }

    private void validate(MonitorRequest request) {
        urlGuard.validate(request.url());
        String webhook = blankToNull(request.alertWebhookUrl());
        if (webhook != null) {
            urlGuard.validate(webhook);
        }
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}