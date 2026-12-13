package com.reitta.reconciliation.repository;

import com.reitta.reconciliation.entity.ReconciliationLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface ReconciliationLogRepository extends JpaRepository<ReconciliationLog, Long> {
    List<ReconciliationLog> findAllByOrderByCreatedAtDescIdDesc();

    long countByNewStatusAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(
            String newStatus, LocalDateTime start, LocalDateTime end);
}
