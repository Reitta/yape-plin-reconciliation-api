package com.reitta.reconciliation.controller;

import com.reitta.reconciliation.dto.PaymentTransactionResponse;
import com.reitta.reconciliation.dto.ReconciliationLogResponse;
import com.reitta.reconciliation.dto.ReconciliationSummaryResponse;
import com.reitta.reconciliation.entity.ReconciliationStatus;
import com.reitta.reconciliation.service.ReconciliationService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class ReconciliationController {

    private final ReconciliationService reconciliation;

    public ReconciliationController(ReconciliationService reconciliation) {
        this.reconciliation = reconciliation;
    }

    @GetMapping("/transactions")
    public List<PaymentTransactionResponse> listTransactions(
            @RequestParam(required = false) ReconciliationStatus reconciliationStatus) {
        return reconciliation.listTransactions(reconciliationStatus);
    }

    @GetMapping("/reconciliations/logs")
    public List<ReconciliationLogResponse> listLogs() {
        return reconciliation.listLogs();
    }

    @GetMapping("/reconciliations/summary")
    public ReconciliationSummaryResponse summary(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return reconciliation.summarize(date == null ? LocalDate.now() : date);
    }
}
