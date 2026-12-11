package com.apimonitor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.apimonitor.alert.AlertLimiter;
import com.apimonitor.check.CheckResult;
import com.apimonitor.check.CheckResultRepository;
import com.apimonitor.check.CheckService;
import com.apimonitor.incident.IncidentRepository;
import com.apimonitor.incident.IncidentService;
import com.apimonitor.monitor.Monitor;
import com.apimonitor.monitor.MonitorRepository;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * Boots the full application context against real PostgreSQL and Redis Testcontainers.
 */
@SpringBootTest(properties = "app.scheduler.enabled=false")
@AutoConfigureMockMvc
@Testcontainers
class ApiMonitorApplicationTests {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

    @Container
    @ServiceConnection(name = "redis")
    static GenericContainer<?> redis = new GenericContainer<>("redis:7-alpine").withExposedPorts(6379);

    @Autowired
    private MockMvc mvc;

    @Autowired
    private MonitorRepository monitorRepository;

    @Autowired
    private CheckService checkService;

    @Autowired
    private CheckResultRepository checkResultRepository;

    @Autowired
    private IncidentService incidentService;

    @Autowired
    private IncidentRepository incidentRepository;
    @Autowired
    AlertLimiter alertLimiter;
    @Test
    void healthEndpointReportsUp() throws Exception {
        mvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void dueMonitorIsClaimedOnlyOnce() {
        Monitor m = monitorRepository.save(new Monitor("claim", "https://8.8.8.8", 60));

        assertThat(checkService.claimDueMonitors()).extracting(Monitor::getId).contains(m.getId());
        assertThat(checkService.claimDueMonitors()).extracting(Monitor::getId).doesNotContain(m.getId());
    }

    @Test
    void opensIncidentAfterThreeFailuresAndClosesOnRecovery() {
        Monitor m = monitorRepository.save(new Monitor("inc", "https://8.8.8.8", 60));
        Instant t = Instant.now();

        for (int i = 0; i < 3; i++) {
            CheckResult failed = checkResultRepository.save(
                    new CheckResult(m.getId(), t.plusSeconds(i), 500, 100, false, "HTTP 500"));
            incidentService.process(failed);

            if (i < 2) {
                assertThat(incidentRepository.findFirstByMonitorIdAndResolvedAtIsNull(m.getId())).isEmpty();
            }
        }

        assertThat(incidentRepository.findFirstByMonitorIdAndResolvedAtIsNull(m.getId())).isPresent();

        CheckResult ok = checkResultRepository.save(
                new CheckResult(m.getId(), t.plusSeconds(3), 200, 80, true, null));
        incidentService.process(ok);

        assertThat(incidentRepository.findFirstByMonitorIdAndResolvedAtIsNull(m.getId())).isEmpty();
    }

    @Test
    void savesAlertTargetsAndRejectsPrivateWebhook() throws Exception {
        String body = """
                {"name":"Alerts","url":"https://8.8.8.8","intervalSeconds":60,"active":true,
                 "alertEmail":"me@example.com","alertWebhookUrl":"%s"}""";

        mvc.perform(post("/api/monitors").contentType(MediaType.APPLICATION_JSON)
                        .content(body.formatted("https://8.8.4.4/hook")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.alertEmail").value("me@example.com"));

        mvc.perform(post("/api/monitors").contentType(MediaType.APPLICATION_JSON)
                        .content(body.formatted("http://169.254.169.254/hook")))
                .andExpect(status().isBadRequest());
    }
    @Test
    void cooldownAllowsOnlyOneDownAlertAndPairsTheRecovery() {
        assertThat(alertLimiter.shouldSendDown(9999L)).isTrue();
        assertThat(alertLimiter.shouldSendDown(9999L)).isFalse();    // flapping: suppressed

        assertThat(alertLimiter.shouldSendRecovery(9999L)).isTrue(); // closes the alert we sent
        assertThat(alertLimiter.shouldSendRecovery(9999L)).isFalse();
    }
}
