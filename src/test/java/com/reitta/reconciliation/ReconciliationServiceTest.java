package com.reitta.reconciliation;

import com.reitta.reconciliation.dto.PaymentWebhookRequest;
import com.reitta.reconciliation.entity.Merchant;
import com.reitta.reconciliation.entity.PaymentOrder;
import com.reitta.reconciliation.entity.PaymentTransaction;
import com.reitta.reconciliation.repository.PaymentOrderRepository;
import com.reitta.reconciliation.repository.PaymentTransactionRepository;
import com.reitta.reconciliation.repository.ReconciliationLogRepository;
import com.reitta.reconciliation.service.ReconciliationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static com.reitta.reconciliation.entity.OrderStatus.DISCREPANCY;
import static com.reitta.reconciliation.entity.OrderStatus.PAID;
import static com.reitta.reconciliation.entity.PaymentProvider.YAPE;
import static com.reitta.reconciliation.entity.ReconciliationStatus.AMOUNT_MISMATCH;
import static com.reitta.reconciliation.entity.ReconciliationStatus.DUPLICATE;
import static com.reitta.reconciliation.entity.ReconciliationStatus.MATCHED;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReconciliationServiceTest {

    private static final long MERCHANT_ID = 1L;
    private static final String ORDER_CODE = "ORD-TEST";
    private static final String OPERATION_CODE = "YAPE-TEST";
    private static final LocalDateTime TRANSACTION_DATE = LocalDateTime.of(2026, 1, 10, 12, 0);

    @Mock private PaymentOrderRepository orders;
    @Mock private PaymentTransactionRepository transactions;
    @Mock private ReconciliationLogRepository logs;
    @InjectMocks private ReconciliationService reconciliation;

    @Test
    void exactAmountMarksOrderPaid() {
        PaymentOrder order = prepareNewPayment();

        var result = reconciliation.processWebhook(payment("25.5"), "{}", MERCHANT_ID);

        assertThat(result.reconciliationStatus()).isEqualTo(MATCHED);
        assertThat(result.idempotentReplay()).isFalse();
        assertThat(order.getStatus()).isEqualTo(PAID);
        assertThat(order.getPaidAt()).isNotNull();
        verify(transactions).save(any(PaymentTransaction.class));
    }

    @Test
    void differentAmountMarksOrderDiscrepancy() {
        PaymentOrder order = prepareNewPayment();

        var result = reconciliation.processWebhook(payment("20.00"), "{}", MERCHANT_ID);

        assertThat(result.reconciliationStatus()).isEqualTo(AMOUNT_MISMATCH);
        assertThat(result.idempotentReplay()).isFalse();
        assertThat(order.getStatus()).isEqualTo(DISCREPANCY);
        assertThat(order.getPaidAt()).isNull();
    }

    @Test
    void replayReturnsOriginalTransactionAndOnlyWritesAuditLog() {
        PaymentOrder order = newOrder();
        order.markPaid(TRANSACTION_DATE);
        PaymentTransaction existing = new PaymentTransaction(OPERATION_CODE, YAPE, new BigDecimal("25.50"),
                "Cliente", TRANSACTION_DATE, MATCHED, order, "{}");
        ReflectionTestUtils.setField(existing, "id", 42L);
        when(transactions.findByOperationCode(OPERATION_CODE)).thenReturn(Optional.of(existing));

        var result = reconciliation.processWebhook(payment("25.50"), "{}", MERCHANT_ID);

        assertThat(result.reconciliationStatus()).isEqualTo(DUPLICATE);
        assertThat(result.idempotentReplay()).isTrue();
        assertThat(result.transactionId()).isEqualTo(42L);
        assertThat(order.getStatus()).isEqualTo(PAID);
        verify(transactions, never()).save(any(PaymentTransaction.class));
        verify(logs).save(any());
        verifyNoInteractions(orders);
    }

    private PaymentOrder prepareNewPayment() {
        PaymentOrder order = newOrder();
        when(orders.findForReconciliation(ORDER_CODE, MERCHANT_ID)).thenReturn(Optional.of(order));
        when(transactions.save(any(PaymentTransaction.class))).thenAnswer(invocation -> invocation.getArgument(0));
        return order;
    }

    private PaymentOrder newOrder() {
        Merchant merchant = new Merchant("Comercio de prueba", "20601234567", "hash", "secret");
        ReflectionTestUtils.setField(merchant, "id", MERCHANT_ID);
        return new PaymentOrder(ORDER_CODE, merchant, "Cliente", new BigDecimal("25.50"), "PEN");
    }

    private PaymentWebhookRequest payment(String amount) {
        return new PaymentWebhookRequest(OPERATION_CODE, YAPE, new BigDecimal(amount), "Cliente",
                ORDER_CODE, TRANSACTION_DATE);
    }
}
