package com.reitta.reconciliation.dto;

import com.reitta.reconciliation.entity.ReconciliationStatus;

public record ReconciliationResultResponse(
        Long transactionId,
        String operationCode,
        String orderCode,
        ReconciliationStatus reconciliationStatus,
        String message,
        boolean idempotentReplay
) {
}
