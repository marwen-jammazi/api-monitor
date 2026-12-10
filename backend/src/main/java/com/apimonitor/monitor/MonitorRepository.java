package com.apimonitor.monitor;

import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MonitorRepository extends JpaRepository<Monitor, Long> {

    List<Monitor> findByActiveTrueAndNextCheckAtLessThanEqual(Instant now);
}