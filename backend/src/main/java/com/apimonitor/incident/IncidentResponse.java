package com.apimonitor.incident;

import java.time.Instant;

public record IncidentResponse(Long id, Instant startedAt, Instant resolvedAt, String lastError) {

    static IncidentResponse from(Incident i) {
        return new IncidentResponse(i.getId(), i.getStartedAt(), i.getResolvedAt(), i.getLastError());
    }
}