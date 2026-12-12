package com.apimonitor.alert;

import static org.assertj.core.api.Assertions.assertThat;

import com.apimonitor.monitor.UrlGuard;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class WebhookSenderTest {

    HttpServer server;
    String hookUrl;
    final AtomicReference<String> received = new AtomicReference<>();

    @BeforeEach
    void start() throws Exception {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/hook", ex -> {
            received.set(new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            ex.sendResponseHeaders(200, -1);
            ex.close();
        });
        server.start();
        hookUrl = "http://127.0.0.1:" + server.getAddress().getPort() + "/hook";
    }

    @AfterEach
    void stop() {
        server.stop(0);
    }

    @Test
    void postsJsonToTheWebhook() {
        WebhookSender sender = new WebhookSender(new UrlGuard() {
            @Override
            public void validate(String url) {
            }
        });
        sender.send(hookUrl, Map.of("event", "incident.opened"));
        assertThat(received.get()).contains("incident.opened");
    }

    @Test
    void neverCallsPrivateAddresses() {
        WebhookSender sender = new WebhookSender(new UrlGuard());
        sender.send(hookUrl, Map.of("event", "incident.opened"));
        assertThat(received.get()).isNull();
    }
}