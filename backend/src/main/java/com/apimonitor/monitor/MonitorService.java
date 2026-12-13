package com.apimonitor.monitor;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class MonitorService {

    private static final int GUEST_MAX_MONITORS = 3;
    private static final int GUEST_MIN_INTERVAL_SECONDS = 60;

    private final MonitorRepository repository;
    private final UrlGuard urlGuard;

    public MonitorService(MonitorRepository repository, UrlGuard urlGuard) {
        this.repository = repository;
        this.urlGuard = urlGuard;
    }

    public List<Monitor> findAll(Long userId) {
        return repository.findByUserIdOrderByIdAsc(userId);
    }

    public Monitor findById(Long id, Long userId) {
        return repository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Monitor not found"));
    }

    // new monitors always start active
    public Monitor create(Long userId, boolean guest, MonitorRequest request) {
        validate(request);
        if (guest) {
            if (repository.countByUserId(userId) >= GUEST_MAX_MONITORS) {
                throw forbidden("Demo accounts are limited to " + GUEST_MAX_MONITORS + " monitors");
            }
            enforceGuestRules(request);
        }
        Monitor monitor = new Monitor(userId, request.name(), request.url().trim(), request.intervalSeconds());
        monitor.setAlertTargets(blankToNull(request.alertEmail()), blankToNull(request.alertWebhookUrl()));
        return repository.save(monitor);
    }

    @Transactional
    public Monitor update(Long userId, boolean guest, Long id, MonitorRequest request) {
        validate(request);
        if (guest) {
            enforceGuestRules(request);
        }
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

    private void enforceGuestRules(MonitorRequest request) {
        if (request.intervalSeconds() < GUEST_MIN_INTERVAL_SECONDS) {
            throw forbidden("Demo accounts need an interval of at least " + GUEST_MIN_INTERVAL_SECONDS + " seconds");
        }
        if (blankToNull(request.alertEmail()) != null || blankToNull(request.alertWebhookUrl()) != null) {
            throw forbidden("Demo accounts can't send alerts. Register to enable them");
        }
    }

    private static ResponseStatusException forbidden(String message) {
        return new ResponseStatusException(HttpStatus.FORBIDDEN, message);
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}