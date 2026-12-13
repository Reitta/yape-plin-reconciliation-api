package com.reitta.reconciliation.dto;

import com.reitta.reconciliation.entity.PaymentProvider;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

public record ReconciliationSummaryResponse(
        LocalDate date,
        long totalOrders,
        long paidOrders,
        long pendingOrders,
        long discrepancyOrders,
        BigDecimal totalExpectedAmount,
        BigDecimal totalMatchedAmount,
        BigDecimal totalDiscrepancyAmount,
        long duplicateAttemptsBlocked,
        Map<PaymentProvider, BigDecimal> matchedAmountsByProvider) {
}
