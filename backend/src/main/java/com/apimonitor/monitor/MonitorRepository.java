package com.apimonitor.monitor;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MonitorRepository extends JpaRepository<Monitor, Long> {
    long countByUserId(Long userId);
    // used by the scheduler: every user's monitors
    List<Monitor> findByActiveTrueAndNextCheckAtLessThanEqual(Instant now);

    // used by the API: only the caller's monitors
    List<Monitor> findByUserIdOrderByIdAsc(Long userId);

    Optional<Monitor> findByIdAndUserId(Long id, Long userId);

}
