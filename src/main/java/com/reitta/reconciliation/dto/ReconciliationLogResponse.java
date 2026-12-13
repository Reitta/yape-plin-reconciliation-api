package com.reitta.reconciliation.dto;

import java.time.LocalDateTime;

public record ReconciliationLogResponse(
        Long id,
        Long transactionId,
        String orderCode,
        String previousStatus,
        String newStatus,
        String notes,
        LocalDateTime createdAt
) {
}
