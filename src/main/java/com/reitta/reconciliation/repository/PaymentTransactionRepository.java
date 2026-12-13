package com.reitta.reconciliation.repository;

import com.reitta.reconciliation.entity.PaymentProvider;
import com.reitta.reconciliation.entity.PaymentTransaction;
import com.reitta.reconciliation.entity.ReconciliationStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.math.BigDecimal;
import java.time.LocalDateTime;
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

    @Query("""
            select t.provider as provider, sum(t.amount) as amount
            from PaymentTransaction t
            where t.reconciliationStatus = :status and t.transactionDate >= :start and t.transactionDate < :end
            group by t.provider
            """)
    List<ProviderTotal> sumAmountsByProvider(ReconciliationStatus status, LocalDateTime start, LocalDateTime end);

    @Query("""
            select coalesce(sum(abs(t.amount - o.expectedAmount)), 0)
            from PaymentTransaction t join t.order o
            where t.reconciliationStatus = :status and t.transactionDate >= :start and t.transactionDate < :end
            """)
    BigDecimal sumDiscrepancies(ReconciliationStatus status, LocalDateTime start, LocalDateTime end);

    interface ProviderTotal {
        PaymentProvider getProvider();
        BigDecimal getAmount();
    }
}
