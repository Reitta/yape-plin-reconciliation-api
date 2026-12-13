package com.reitta.reconciliation.service;

import com.reitta.reconciliation.dto.PaymentTransactionResponse;
import com.reitta.reconciliation.dto.PaymentWebhookRequest;
import com.reitta.reconciliation.dto.ReconciliationLogResponse;
import com.reitta.reconciliation.dto.ReconciliationResultResponse;
import com.reitta.reconciliation.dto.ReconciliationSummaryResponse;
import com.reitta.reconciliation.entity.OrderStatus;
import com.reitta.reconciliation.entity.PaymentOrder;
import com.reitta.reconciliation.entity.PaymentProvider;
import com.reitta.reconciliation.entity.PaymentTransaction;
import com.reitta.reconciliation.entity.ReconciliationLog;
import com.reitta.reconciliation.entity.ReconciliationStatus;
import com.reitta.reconciliation.repository.PaymentOrderRepository;
import com.reitta.reconciliation.repository.PaymentTransactionRepository;
import com.reitta.reconciliation.repository.ReconciliationLogRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class ReconciliationService {

    private static final int OPERATION_LOCK_BUCKETS = 256;

    private final PaymentOrderRepository orders;
    private final PaymentTransactionRepository transactions;
    private final ReconciliationLogRepository logs;

    public ReconciliationService(
            PaymentOrderRepository orders,
            PaymentTransactionRepository transactions,
            ReconciliationLogRepository logs) {
        this.orders = orders;
        this.transactions = transactions;
        this.logs = logs;
    }

    @Transactional
    public ReconciliationResultResponse processWebhook(PaymentWebhookRequest request, String rawPayload, Long merchantId) {
        // Lock before reading, including when the operation has no transaction row yet.
        transactions.lockOperationBucket(Math.floorMod(request.operationCode().hashCode(), OPERATION_LOCK_BUCKETS));
        Optional<PaymentTransaction> existing = transactions.findByOperationCode(request.operationCode());
        if (existing.isPresent()) {
            PaymentTransaction transaction = existing.get();
            if (transaction.getOrder() != null && !transaction.getOrder().getMerchant().getId().equals(merchantId)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "El código de operación ya fue procesado.");
            }
            return recordReplay(transaction);
        }

        String orderCode = StringUtils.hasText(request.orderCode()) ? request.orderCode().strip() : null;
        PaymentOrder order = orderCode == null ? null : orders.findForReconciliation(orderCode, merchantId).orElse(null);
        OrderStatus previousStatus = order == null ? null : order.getStatus();
        ReconciliationStatus result;
        String message;

        if (order == null) {
            result = ReconciliationStatus.ORPHAN;
            message = "No se encontró una orden para vincular el pago.";
        } else if (previousStatus != OrderStatus.PENDING) {
            result = ReconciliationStatus.AMOUNT_MISMATCH;
            message = "La orden está en estado " + previousStatus + " y no admite conciliación automática.";
        } else if (request.amount().compareTo(order.getExpectedAmount()) == 0) {
            order.markPaid(LocalDateTime.now());
            result = ReconciliationStatus.MATCHED;
            message = "El monto coincidió y la orden quedó en estado PAID.";
        } else {
            order.markDiscrepancy();
            result = ReconciliationStatus.AMOUNT_MISMATCH;
            message = "El monto no coincidió y la orden quedó en estado DISCREPANCY.";
        }

        PaymentTransaction transaction = transactions.save(new PaymentTransaction(
                request.operationCode(), request.provider(), request.amount(), request.senderName(),
                request.transactionDate(), result, order, rawPayload));
        logs.save(new ReconciliationLog(transaction.getId(), orderCode,
                previousStatus == null ? null : previousStatus.name(), result.name(), message));
        return new ReconciliationResultResponse(
                transaction.getId(), transaction.getOperationCode(), orderCode, result, message, false);
    }

    private ReconciliationResultResponse recordReplay(PaymentTransaction transaction) {
        String orderCode = linkedOrderCode(transaction);
        String message = "El código de operación ya fue procesado.";
        ReconciliationStatus duplicate = ReconciliationStatus.DUPLICATE;
        logs.save(new ReconciliationLog(
                transaction.getId(), orderCode, transaction.getReconciliationStatus().name(),
                duplicate.name(), message));
        return new ReconciliationResultResponse(
                transaction.getId(), transaction.getOperationCode(), orderCode, duplicate, message, true);
    }

    @Transactional(readOnly = true)
    public List<PaymentTransactionResponse> listTransactions(ReconciliationStatus status) {
        List<PaymentTransaction> results = status == null
                ? transactions.findAllByOrderByCreatedAtDescIdDesc()
                : transactions.findByReconciliationStatusOrderByCreatedAtDescIdDesc(status);
        return results.stream().map(transaction -> new PaymentTransactionResponse(
                transaction.getId(), transaction.getOperationCode(), transaction.getProvider(),
                transaction.getAmount(), transaction.getSenderName(), transaction.getTransactionDate(),
                transaction.getReconciliationStatus(), linkedOrderCode(transaction), transaction.getCreatedAt()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ReconciliationLogResponse> listLogs() {
        return logs.findAllByOrderByCreatedAtDescIdDesc().stream()
                .map(log -> new ReconciliationLogResponse(
                        log.getId(), log.getTransactionId(), log.getOrderCode(), log.getPreviousStatus(),
                        log.getNewStatus(), log.getNotes(), log.getCreatedAt()))
                .toList();
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public ReconciliationSummaryResponse summarize(LocalDate date) {
        LocalDateTime start = date.atStartOfDay();
        LocalDateTime end = date.plusDays(1).atStartOfDay();

        long totalOrders = 0;
        BigDecimal totalExpectedAmount = BigDecimal.ZERO;
        Map<OrderStatus, Long> ordersByStatus = new EnumMap<>(OrderStatus.class);
        for (var total : orders.summarizeByStatus(start, end)) {
            totalOrders += total.getOrderCount();
            totalExpectedAmount = totalExpectedAmount.add(total.getExpectedAmount());
            ordersByStatus.put(total.getStatus(), total.getOrderCount());
        }

        Map<PaymentProvider, BigDecimal> matchedByProvider = new EnumMap<>(PaymentProvider.class);
        for (PaymentProvider provider : PaymentProvider.values()) {
            matchedByProvider.put(provider, BigDecimal.ZERO);
        }
        BigDecimal totalMatchedAmount = BigDecimal.ZERO;
        for (var total : transactions.sumAmountsByProvider(ReconciliationStatus.MATCHED, start, end)) {
            matchedByProvider.put(total.getProvider(), total.getAmount());
            totalMatchedAmount = totalMatchedAmount.add(total.getAmount());
        }

        BigDecimal discrepancies = transactions.sumDiscrepancies(ReconciliationStatus.AMOUNT_MISMATCH, start, end);
        long duplicateAttempts = logs.countByNewStatusAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(
                ReconciliationStatus.DUPLICATE.name(), start, end);
        return new ReconciliationSummaryResponse(date, totalOrders,
                ordersByStatus.getOrDefault(OrderStatus.PAID, 0L),
                ordersByStatus.getOrDefault(OrderStatus.PENDING, 0L),
                ordersByStatus.getOrDefault(OrderStatus.DISCREPANCY, 0L),
                totalExpectedAmount, totalMatchedAmount, discrepancies, duplicateAttempts, matchedByProvider);
    }

    private static String linkedOrderCode(PaymentTransaction transaction) {
        PaymentOrder order = transaction.getOrder();
        return order == null ? null : order.getOrderCode();
    }
}
