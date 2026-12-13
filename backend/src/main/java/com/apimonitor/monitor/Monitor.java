package com.apimonitor.monitor;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "monitors")
public class Monitor {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long userId;
    private String name;
    private String url;
    private int intervalSeconds;
    private boolean active = true;
    private Instant createdAt = Instant.now();
    private Instant nextCheckAt = Instant.now();
    private String alertEmail;
    private String alertWebhookUrl;

    protected Monitor() {
        // required by JPA
    }

    public Monitor(Long userId, String name, String url, int intervalSeconds) {
        this.userId = userId;
        this.name = name;
        this.url = url;
        this.intervalSeconds = intervalSeconds;
    }

    public void update(String name, String url, int intervalSeconds, boolean active) {
        this.name = name;
        this.url = url;
        this.intervalSeconds = intervalSeconds;
        this.active = active;
    }

    public void scheduleNext(Instant from) {
        this.nextCheckAt = from.plusSeconds(intervalSeconds);
    }

    public void setAlertTargets(String alertEmail, String alertWebhookUrl) {
        this.alertEmail = alertEmail;
        this.alertWebhookUrl = alertWebhookUrl;
    }

    public boolean hasAlertTargets() {
        return alertEmail != null || alertWebhookUrl != null;
    }

    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public String getName() { return name; }
    public String getUrl() { return url; }
    public int getIntervalSeconds() { return intervalSeconds; }
    public boolean isActive() { return active; }
    public Instant getCreatedAt() { return createdAt; }
    public String getAlertEmail() { return alertEmail; }
    public String getAlertWebhookUrl() { return alertWebhookUrl; }
}