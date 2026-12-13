package com.reitta.reconciliation.repository;

import com.reitta.reconciliation.entity.PaymentTransaction;
import com.reitta.reconciliation.entity.ReconciliationStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface PaymentTransactionRepository extends JpaRepository<PaymentTransaction, Long> {
    Optional<PaymentTransaction> findByOperationCode(String operationCode);

    @Query(value = "SELECT bucket FROM webhook_operation_locks WHERE bucket = :bucket FOR UPDATE", nativeQuery = true)
    int lockOperationBucket(int bucket);

    @EntityGraph(attributePaths = "order")
    List<PaymentTransaction> findAllByOrderByCreatedAtDescIdDesc();

    @EntityGraph(attributePaths = "order")
    List<PaymentTransaction> findByReconciliationStatusOrderByCreatedAtDescIdDesc(ReconciliationStatus status);
}
