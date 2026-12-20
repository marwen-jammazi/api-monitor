package com.apimonitor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.apimonitor.alert.AlertLimiter;
import com.apimonitor.auth.GuestRateLimiter;
import com.apimonitor.auth.User;
import com.apimonitor.auth.UserRepository;
import com.apimonitor.check.CheckResult;
import com.apimonitor.check.CheckResultRepository;
import com.apimonitor.check.CheckService;
import com.apimonitor.incident.IncidentRepository;
import com.apimonitor.incident.IncidentService;
import com.apimonitor.monitor.Monitor;
import com.apimonitor.monitor.MonitorRepository;
import com.jayway.jsonpath.JsonPath;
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
    private AlertLimiter alertLimiter;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private GuestRateLimiter guestRateLimiter;

    // ---------- helpers ----------

    private Long newUserId() {
        return userRepository.save(
                new User("owner" + System.nanoTime() + "@example.com", "not-a-real-hash", false)).getId();
    }

    private String bearerToken() throws Exception {
        String email = "user" + System.nanoTime() + "@example.com";
        String json = mvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"%s\",\"password\":\"password123\"}".formatted(email)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return "Bearer " + JsonPath.read(json, "$.token");
    }

    private String guestToken() throws Exception {
        String json = mvc.perform(post("/api/auth/guest"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return "Bearer " + JsonPath.read(json, "$.token");
    }

    // ---------- tests ----------

    @Test
    void healthEndpointReportsUp() throws Exception {
        mvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void createsMonitorAndRejectsPrivateUrl() throws Exception {
        String auth = bearerToken();
        String body = """
                {"name":"Demo","url":"%s","intervalSeconds":60,"active":true}""";

        mvc.perform(post("/api/monitors").header("Authorization", auth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body.formatted("https://8.8.8.8")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber());

        mvc.perform(post("/api/monitors").header("Authorization", auth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body.formatted("http://127.0.0.1")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void dueMonitorIsClaimedOnlyOnce() {
        Monitor m = monitorRepository.save(new Monitor(newUserId(), "claim", "https://8.8.8.8", 60));

        assertThat(checkService.claimDueMonitors()).extracting(Monitor::getId).contains(m.getId());
        assertThat(checkService.claimDueMonitors()).extracting(Monitor::getId).doesNotContain(m.getId());
    }

    @Test
    void opensIncidentAfterThreeFailuresAndClosesOnRecovery() {
        Monitor m = monitorRepository.save(new Monitor(newUserId(), "inc", "https://8.8.8.8", 60));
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
        String auth = bearerToken();
        String body = """
                {"name":"Alerts","url":"https://8.8.8.8","intervalSeconds":60,"active":true,
                 "alertEmail":"me@example.com","alertWebhookUrl":"%s"}""";

        mvc.perform(post("/api/monitors").header("Authorization", auth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body.formatted("https://8.8.4.4/hook")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.alertEmail").value("me@example.com"));

        mvc.perform(post("/api/monitors").header("Authorization", auth)
                        .contentType(MediaType.APPLICATION_JSON)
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

    @Test
    void registerLoginAndProtectedEndpoints() throws Exception {
        String creds = "{\"email\":\"login-test@example.com\",\"password\":\"password123\"}";
        String wrong = "{\"email\":\"login-test@example.com\",\"password\":\"not-the-password\"}";

        mvc.perform(get("/api/monitors")).andExpect(status().isUnauthorized());

        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(creds))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(creds))
                .andExpect(status().isConflict());

        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(wrong))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(creds))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isString());
    }

    @Test
    void usersCannotSeeEachOthersMonitors() throws Exception {
        String alice = bearerToken();
        String bob = bearerToken();
        String body = "{\"name\":\"Private\",\"url\":\"https://8.8.8.8\",\"intervalSeconds\":60,\"active\":true}";

        String created = mvc.perform(post("/api/monitors").header("Authorization", alice)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Integer id = JsonPath.read(created, "$.id");

        mvc.perform(get("/api/monitors/" + id).header("Authorization", alice)).andExpect(status().isOk());

        mvc.perform(get("/api/monitors/" + id).header("Authorization", bob)).andExpect(status().isNotFound());
        mvc.perform(get("/api/monitors/" + id + "/results").header("Authorization", bob))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/monitors/" + id + "/incidents").header("Authorization", bob))
                .andExpect(status().isNotFound());
        mvc.perform(delete("/api/monitors/" + id).header("Authorization", bob)).andExpect(status().isNotFound());
        mvc.perform(get("/api/monitors").header("Authorization", bob)).andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void guestAccountHasLimits() throws Exception {
        String template = """
                {"name":"Guest","url":"https://8.8.8.8","intervalSeconds":%d,"active":true%s}""";
        String auth = guestToken();

        for (int i = 0; i < 3; i++) {
            mvc.perform(post("/api/monitors").header("Authorization", auth)
                            .contentType(MediaType.APPLICATION_JSON).content(template.formatted(60, "")))
                    .andExpect(status().isCreated());
        }
        mvc.perform(post("/api/monitors").header("Authorization", auth)
                        .contentType(MediaType.APPLICATION_JSON).content(template.formatted(60, "")))
                .andExpect(status().isForbidden());   // a 4th monitor

        String fresh = guestToken();
        mvc.perform(post("/api/monitors").header("Authorization", fresh)
                        .contentType(MediaType.APPLICATION_JSON).content(template.formatted(30, "")))
                .andExpect(status().isForbidden());   // checks too frequent
        mvc.perform(post("/api/monitors").header("Authorization", fresh)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(template.formatted(60, ",\"alertEmail\":\"a@example.com\"")))
                .andExpect(status().isForbidden());   // alerts are not allowed
        mvc.perform(post("/api/monitors").header("Authorization", fresh)
                        .contentType(MediaType.APPLICATION_JSON).content(template.formatted(60, "")))
                .andExpect(status().isCreated());     // a normal monitor is fine
    }

    @Test
    void guestLoginIsRateLimitedPerIp() {
        for (int i = 0; i < 10; i++) {
            assertThat(guestRateLimiter.allow("203.0.113.7")).isTrue();
        }
        assertThat(guestRateLimiter.allow("203.0.113.7")).isFalse();
        assertThat(guestRateLimiter.allow("203.0.113.8")).isTrue();   // other IPs are unaffected
    }

    @Test
    void statsReportUptimeAndLatency() throws Exception {
        String auth = bearerToken();
        String body = "{\"name\":\"Stats\",\"url\":\"https://8.8.8.8\",\"intervalSeconds\":60,\"active\":true}";
        String created = mvc.perform(post("/api/monitors").header("Authorization", auth)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Long id = ((Number) JsonPath.read(created, "$.id")).longValue();

        Instant now = Instant.now();
        checkResultRepository.save(new CheckResult(id, now.minusSeconds(400), 200, 100, true, null));
        checkResultRepository.save(new CheckResult(id, now.minusSeconds(300), 200, 200, true, null));
        checkResultRepository.save(new CheckResult(id, now.minusSeconds(200), 200, 300, true, null));
        checkResultRepository.save(new CheckResult(id, now.minusSeconds(100), 500, 50, false, "HTTP 500"));

        mvc.perform(get("/api/monitors/" + id + "/stats?range=24h").header("Authorization", auth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalChecks").value(4))
                .andExpect(jsonPath("$.uptimePercent").value(75.0))
                .andExpect(jsonPath("$.avgLatencyMs").value(200.0))
                .andExpect(jsonPath("$.series").isNotEmpty());

        mvc.perform(get("/api/monitors/" + id + "/stats?range=bogus").header("Authorization", auth))
                .andExpect(status().isBadRequest());
    }

    @Test
    void corsAllowsTheFrontendOrigin() throws Exception {
        mvc.perform(options("/api/monitors")
                        .header("Origin", "http://localhost:5173")
                        .header("Access-Control-Request-Method", "GET")
                        .header("Access-Control-Request-Headers", "authorization"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"));
    }
}