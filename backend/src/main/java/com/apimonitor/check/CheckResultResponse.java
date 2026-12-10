package com.apimonitor.check;

import java.time.Instant;

public record CheckResultResponse(
        Instant checkedAt, Integer statusCode, int latencyMs, boolean success, String error) {

    static CheckResultResponse from(CheckResult r) {
        return new CheckResultResponse(r.getCheckedAt(), r.getStatusCode(),
                r.getLatencyMs(), r.isSuccess(), r.getError());
    }
}