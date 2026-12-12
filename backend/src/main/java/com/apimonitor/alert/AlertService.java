package com.apimonitor.alert;

import com.apimonitor.incident.IncidentEvent;
import com.apimonitor.monitor.Monitor;
import com.apimonitor.monitor.MonitorRepository;
import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class AlertService {

    private static final Logger log = LoggerFactory.getLogger(AlertService.class);

    private final MonitorRepository monitors;
    private final AlertLimiter limiter;
    private final EmailSender emailSender;
    private final WebhookSender webhookSender;

    public AlertService(MonitorRepository monitors, AlertLimiter limiter,
                        EmailSender emailSender, WebhookSender webhookSender) {
        this.monitors = monitors;
        this.limiter = limiter;
        this.emailSender = emailSender;
        this.webhookSender = webhookSender;
    }

    // runs only after the incident has really been saved
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onIncident(IncidentEvent event) {
        Monitor monitor = monitors.findById(event.monitorId()).orElse(null);
        if (monitor == null || !monitor.hasAlertTargets()) {
            return;
        }

        boolean opened = event.type() == IncidentEvent.Type.OPENED;
        boolean allowed = opened
                ? limiter.shouldSendDown(monitor.getId())
                : limiter.shouldSendRecovery(monitor.getId());
        if (!allowed) {
            log.info("Alert for monitor {} suppressed by cooldown", monitor.getId());
            return;
        }

        String subject = (opened ? "[DOWN] " : "[RECOVERED] ") + monitor.getName();
        String body = opened
                ? "%s (%s) is DOWN.%nStarted: %s%nLast error: %s"
                .formatted(monitor.getName(), monitor.getUrl(), event.at(), event.error())
                : "%s (%s) has RECOVERED at %s."
                .formatted(monitor.getName(), monitor.getUrl(), event.at());

        if (monitor.getAlertEmail() != null) {
            emailSender.send(monitor.getAlertEmail(), subject, body);
        }
        if (monitor.getAlertWebhookUrl() != null) {
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("event", opened ? "incident.opened" : "incident.resolved");
            payload.put("monitor", monitor.getName());
            payload.put("url", monitor.getUrl());
            payload.put("incidentId", event.incidentId());
            payload.put("at", event.at().toString());
            payload.put("error", event.error());
            webhookSender.send(monitor.getAlertWebhookUrl(), payload);
        }
    }
}