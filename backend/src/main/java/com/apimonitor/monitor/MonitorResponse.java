package com.apimonitor.monitor;

import java.time.Instant;

public record MonitorResponse(
        Long id, String name, String url, int intervalSeconds, boolean active, Instant createdAt) {

    static MonitorResponse from(Monitor m) {
        return new MonitorResponse(m.getId(), m.getName(), m.getUrl(),
                m.getIntervalSeconds(), m.isActive(), m.getCreatedAt());
    }
}