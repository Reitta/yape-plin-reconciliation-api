package com.reitta.reconciliation.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "payment_transactions", indexes = {
        @Index(name = "ux_payment_transactions_operation_code", columnList = "operation_code", unique = true)
})
public class PaymentTransaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, updatable = false)
    private String operationCode;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private PaymentProvider provider;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal amount;

    private String senderName;

    @Column(nullable = false)
    private LocalDateTime transactionDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private ReconciliationStatus reconciliationStatus;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id")
    private PaymentOrder order;

    @Column(columnDefinition = "TEXT")
    private String rawPayload;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    protected PaymentTransaction() {
    }

    public PaymentTransaction(
            String operationCode,
            PaymentProvider provider,
            BigDecimal amount,
            String senderName,
            LocalDateTime transactionDate,
            ReconciliationStatus reconciliationStatus,
            PaymentOrder order,
            String rawPayload) {
        this.operationCode = operationCode;
        this.provider = provider;
        this.amount = amount;
        this.senderName = senderName;
        this.transactionDate = transactionDate;
        this.reconciliationStatus = reconciliationStatus;
        this.order = order;
        this.rawPayload = rawPayload;
    }

    public Long getId() {
        return id;
    }

    public String getOperationCode() {
        return operationCode;
    }

    public PaymentProvider getProvider() {
        return provider;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getSenderName() {
        return senderName;
    }

    public LocalDateTime getTransactionDate() {
        return transactionDate;
    }

    public ReconciliationStatus getReconciliationStatus() {
        return reconciliationStatus;
    }

    public PaymentOrder getOrder() {
        return order;
    }

    public String getRawPayload() {
        return rawPayload;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
