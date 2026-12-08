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
        urlGuard.validate(request.url());
        return repository.save(
                new Monitor(request.name(), request.url().trim(), request.intervalSeconds()));
    }

    @Transactional
    public Monitor update(Long id, MonitorRequest request) {
        urlGuard.validate(request.url());
        Monitor monitor = findById(id);
        monitor.update(request.name(), request.url().trim(), request.intervalSeconds(), request.active());
        return monitor; // saved automatically when the transaction ends
    }

    public void delete(Long id) {
        repository.delete(findById(id));
    }
}