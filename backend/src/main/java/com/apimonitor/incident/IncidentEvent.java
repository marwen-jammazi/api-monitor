package com.apimonitor.incident;

import java.time.Instant;

public record IncidentEvent(Type type, Long monitorId, Long incidentId, Instant at, String error) {

    public enum Type { OPENED, RESOLVED }
}