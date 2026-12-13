package com.reitta.reconciliation.repository;

import com.reitta.reconciliation.entity.PaymentTransaction;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PaymentTransactionRepository extends JpaRepository<PaymentTransaction, Long> {
    Optional<PaymentTransaction> findByOperationCode(String operationCode);
}
