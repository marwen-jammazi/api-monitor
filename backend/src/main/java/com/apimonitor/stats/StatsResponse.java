package com.apimonitor.stats;

import java.time.Instant;
import java.util.List;

public record StatsResponse(
        String range,
        long totalChecks,
        Double uptimePercent,    // null when there are no checks yet
        Double avgLatencyMs,
        Double p95LatencyMs,
        List<Point> series) {

    public record Point(Instant time, Double avgLatencyMs, long checks, long failures) {
    }
}