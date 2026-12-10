package com.apimonitor.check;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "check_results")
public class CheckResult {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long monitorId;
    private Instant checkedAt;
    private Integer statusCode;   // null when no response came back
    private int latencyMs;
    private boolean success;
    private String error;

    protected CheckResult() {
    }

    public CheckResult(Long monitorId, Instant checkedAt, Integer statusCode,
                       int latencyMs, boolean success, String error) {
        this.monitorId = monitorId;
        this.checkedAt = checkedAt;
        this.statusCode = statusCode;
        this.latencyMs = latencyMs;
        this.success = success;
        this.error = error;
    }

    public Long getId() { return id; }
    public Long getMonitorId() { return monitorId; }
    public Instant getCheckedAt() { return checkedAt; }
    public Integer getStatusCode() { return statusCode; }
    public int getLatencyMs() { return latencyMs; }
    public boolean isSuccess() { return success; }
    public String getError() { return error; }
}