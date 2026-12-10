package com.apimonitor.incident;

import com.apimonitor.check.CheckResult;
import com.apimonitor.check.CheckResultRepository;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class IncidentService {

    private static final Logger log = LoggerFactory.getLogger(IncidentService.class);
    static final int FAILURE_THRESHOLD = 3;

    private final IncidentRepository incidents;
    private final CheckResultRepository results;

    public IncidentService(IncidentRepository incidents, CheckResultRepository results) {
        this.incidents = incidents;
        this.results = results;
    }

    /** Call this after a check result has been saved. */
    @Transactional
    public void process(CheckResult latest) {
        Long monitorId = latest.getMonitorId();
        Optional<Incident> open = incidents.findFirstByMonitorIdAndResolvedAtIsNull(monitorId);

        if (latest.isSuccess()) {
            open.ifPresent(incident -> {
                incident.resolve(latest.getCheckedAt());
                log.info("Incident {} resolved for monitor {}", incident.getId(), monitorId);
            });
            return;
        }

        if (open.isPresent()) {
            return;   // already tracking this outage
        }

        List<CheckResult> recent = results.findTop3ByMonitorIdOrderByCheckedAtDesc(monitorId);
        boolean threeInARow = recent.size() == FAILURE_THRESHOLD
                && recent.stream().noneMatch(CheckResult::isSuccess);
        if (threeInARow) {
            Incident incident = incidents.save(new Incident(
                    monitorId, recent.get(recent.size() - 1).getCheckedAt(), latest.getError()));
            log.warn("Incident {} opened for monitor {}", incident.getId(), monitorId);
        }
    }
}