package com.reitta.reconciliation.repository;

import com.reitta.reconciliation.entity.ReconciliationLog;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReconciliationLogRepository extends JpaRepository<ReconciliationLog, Long> {
}
