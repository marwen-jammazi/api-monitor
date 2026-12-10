package com.apimonitor.check;

import com.apimonitor.monitor.Monitor;
import com.apimonitor.monitor.UrlGuard;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import org.springframework.stereotype.Component;

@Component
public class HttpChecker {

    private final HttpClient client = HttpClient.newBuilder()
            .followRedirects(HttpClient.Redirect.NEVER)   // a redirect could point to a private address
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    private final UrlGuard urlGuard;

    public HttpChecker(UrlGuard urlGuard) {
        this.urlGuard = urlGuard;
    }

    public CheckResult check(Monitor monitor) {
        Instant checkedAt = Instant.now();
        long start = System.nanoTime();
        try {
            urlGuard.validate(monitor.getUrl());   // validate again right before the request
            HttpRequest request = HttpRequest.newBuilder(URI.create(monitor.getUrl()))
                    .timeout(Duration.ofSeconds(10))
                    .header("User-Agent", "ApiMonitor/1.0")
                    .GET()
                    .build();
            HttpResponse<Void> response = client.send(request, HttpResponse.BodyHandlers.discarding());
            int latency = elapsedMs(start);
            int code = response.statusCode();
            boolean ok = code >= 200 && code < 400;
            return new CheckResult(monitor.getId(), checkedAt, code, latency, ok, ok ? null : "HTTP " + code);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return failure(monitor, checkedAt, start, "Interrupted");
        } catch (Exception e) {
            return failure(monitor, checkedAt, start, e.getClass().getSimpleName() + ": " + e.getMessage());
        }
    }

    private CheckResult failure(Monitor monitor, Instant checkedAt, long start, String error) {
        String shortError = error.length() > 255 ? error.substring(0, 255) : error;
        return new CheckResult(monitor.getId(), checkedAt, null, elapsedMs(start), false, shortError);
    }

    private int elapsedMs(long startNanos) {
        return (int) ((System.nanoTime() - startNanos) / 1_000_000);
    }
}