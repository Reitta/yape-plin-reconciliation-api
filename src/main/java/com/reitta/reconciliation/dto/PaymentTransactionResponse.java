package com.reitta.reconciliation.dto;

import com.reitta.reconciliation.entity.PaymentProvider;
import com.reitta.reconciliation.entity.ReconciliationStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PaymentTransactionResponse(
        Long id,
        String operationCode,
        PaymentProvider provider,
        BigDecimal amount,
        String senderName,
        LocalDateTime transactionDate,
        ReconciliationStatus reconciliationStatus,
        String orderCode,
        LocalDateTime createdAt
) {
}
