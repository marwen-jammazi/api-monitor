package com.apimonitor.incident;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface IncidentRepository extends JpaRepository<Incident, Long> {

    Optional<Incident> findFirstByMonitorIdAndResolvedAtIsNull(Long monitorId);

    List<Incident> findByMonitorIdOrderByStartedAtDesc(Long monitorId);
}