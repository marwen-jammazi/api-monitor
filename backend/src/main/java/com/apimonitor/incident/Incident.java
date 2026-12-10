package com.apimonitor.incident;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "incidents")
public class Incident {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long monitorId;
    private Instant startedAt;
    private Instant resolvedAt;   // null while the incident is still open
    private String lastError;

    protected Incident() {
    }

    public Incident(Long monitorId, Instant startedAt, String lastError) {
        this.monitorId = monitorId;
        this.startedAt = startedAt;
        this.lastError = lastError;
    }

    public void resolve(Instant when) {
        this.resolvedAt = when;
    }

    public Long getId() { return id; }
    public Long getMonitorId() { return monitorId; }
    public Instant getStartedAt() { return startedAt; }
    public Instant getResolvedAt() { return resolvedAt; }
    public String getLastError() { return lastError; }
}