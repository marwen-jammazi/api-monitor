package com.apimonitor;
import static org.assertj.core.api.Assertions.assertThat;
import com.apimonitor.check.CheckService;
import com.apimonitor.monitor.Monitor;
import com.apimonitor.monitor.MonitorRepository;
import com.apimonitor.check.CheckService;
import com.apimonitor.monitor.Monitor;
import com.apimonitor.monitor.MonitorRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Boots the whole app against real Postgres and Redis containers. */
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
    MockMvc mvc;
    @Autowired
    MonitorRepository monitorRepository;

    @Autowired
    CheckService checkService;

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
}
