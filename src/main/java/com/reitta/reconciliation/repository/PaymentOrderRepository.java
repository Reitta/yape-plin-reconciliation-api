package com.reitta.reconciliation.repository;

import com.reitta.reconciliation.entity.OrderStatus;
import com.reitta.reconciliation.entity.PaymentOrder;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface PaymentOrderRepository extends JpaRepository<PaymentOrder, Long> {
    Optional<PaymentOrder> findByOrderCode(String orderCode);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select paymentOrder from PaymentOrder paymentOrder
            where paymentOrder.orderCode = :orderCode and paymentOrder.merchant.id = :merchantId
            """)
    Optional<PaymentOrder> findForReconciliation(String orderCode, Long merchantId);

    @EntityGraph(attributePaths = "merchant")
    List<PaymentOrder> findByStatusOrderByCreatedAtDescIdDesc(OrderStatus status);

    @EntityGraph(attributePaths = "merchant")
    List<PaymentOrder> findAllByOrderByCreatedAtDescIdDesc();

    @Query("""
            select o.status as status, count(o) as orderCount, sum(o.expectedAmount) as expectedAmount
            from PaymentOrder o where o.createdAt >= :start and o.createdAt < :end
            group by o.status
            """)
    List<OrderTotals> summarizeByStatus(LocalDateTime start, LocalDateTime end);

    interface OrderTotals {
        OrderStatus getStatus();
        long getOrderCount();
        BigDecimal getExpectedAmount();
    }
}
