package com.apimonitor.check;

import static org.assertj.core.api.Assertions.assertThat;

import com.apimonitor.monitor.Monitor;
import com.apimonitor.monitor.UrlGuard;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class HttpCheckerTest {

    static HttpServer server;
    static int port;

    // a guard that allows everything, because our test server is on localhost
    private final HttpChecker permissive = new HttpChecker(new UrlGuard() {
        @Override
        public void validate(String url) {
        }
    });

    @BeforeAll
    static void startServer() throws Exception {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/ok", ex -> {
            ex.sendResponseHeaders(200, -1);
            ex.close();
        });
        server.createContext("/fail", ex -> {
            ex.sendResponseHeaders(500, -1);
            ex.close();
        });
        server.start();
        port = server.getAddress().getPort();
    }

    @AfterAll
    static void stopServer() {
        server.stop(0);
    }

    private Monitor monitorFor(String path) {
        return new Monitor(1L, "test", "http://127.0.0.1:" + port + path, 60);
    }

    @Test
    void reportsSuccessFor200() {
        CheckResult result = permissive.check(monitorFor("/ok"));
        assertThat(result.isSuccess()).isTrue();
        assertThat(result.getStatusCode()).isEqualTo(200);
    }

    @Test
    void reportsFailureFor500() {
        CheckResult result = permissive.check(monitorFor("/fail"));
        assertThat(result.isSuccess()).isFalse();
        assertThat(result.getError()).isEqualTo("HTTP 500");
    }

    @Test
    void reportsFailureWhenNothingIsListening() {
        Monitor dead = new Monitor(1L, "dead", "http://127.0.0.1:1", 60);
        CheckResult result = permissive.check(dead);
        assertThat(result.isSuccess()).isFalse();
        assertThat(result.getStatusCode()).isNull();
    }

    @Test
    void realGuardBlocksPrivateAddresses() {
        HttpChecker strict = new HttpChecker(new UrlGuard());
        CheckResult result = strict.check(monitorFor("/ok"));
        assertThat(result.isSuccess()).isFalse();
        assertThat(result.getError()).contains("private");
    }
}