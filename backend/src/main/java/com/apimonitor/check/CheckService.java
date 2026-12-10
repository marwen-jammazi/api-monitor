package com.apimonitor.check;

import com.apimonitor.incident.IncidentService;
import com.apimonitor.monitor.Monitor;
import com.apimonitor.monitor.MonitorRepository;
import java.time.Instant;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CheckService {

    private static final Logger log = LoggerFactory.getLogger(CheckService.class);

    private final MonitorRepository monitors;
    private final CheckResultRepository results;
    private final HttpChecker checker;
    private final IncidentService incidentService;

    public CheckService(MonitorRepository monitors, CheckResultRepository results,
                        HttpChecker checker, IncidentService incidentService) {
        this.monitors = monitors;
        this.results = results;
        this.checker = checker;
        this.incidentService = incidentService;
    }

    /** Finds due monitors and pushes their next check time forward, so nobody else picks them up. */
    @Transactional
    public List<Monitor> claimDueMonitors() {
        Instant now = Instant.now();
        List<Monitor> due = monitors.findByActiveTrueAndNextCheckAtLessThanEqual(now);
        due.forEach(m -> m.scheduleNext(now));
        return due;
    }

    public void runCheck(Monitor monitor) {
        CheckResult result = results.save(checker.check(monitor));
        log.info("Checked {} -> success={} status={} latency={}ms",
                monitor.getUrl(), result.isSuccess(), result.getStatusCode(), result.getLatencyMs());
        incidentService.process(result);
    }
}