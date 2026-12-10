package com.apimonitor.check;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CheckResultRepository extends JpaRepository<CheckResult, Long> {

    List<CheckResult> findTop100ByMonitorIdOrderByCheckedAtDesc(Long monitorId);

    List<CheckResult> findTop3ByMonitorIdOrderByCheckedAtDesc(Long monitorId);
}