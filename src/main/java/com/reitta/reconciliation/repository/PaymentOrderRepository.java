package com.reitta.reconciliation.repository;

import com.reitta.reconciliation.entity.OrderStatus;
import com.reitta.reconciliation.entity.PaymentOrder;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface PaymentOrderRepository extends JpaRepository<PaymentOrder, Long> {
    Optional<PaymentOrder> findByOrderCode(String orderCode);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select paymentOrder from PaymentOrder paymentOrder where paymentOrder.orderCode = :orderCode")
    Optional<PaymentOrder> findForReconciliation(String orderCode);

    @EntityGraph(attributePaths = "merchant")
    List<PaymentOrder> findByStatusOrderByCreatedAtDescIdDesc(OrderStatus status);

    @EntityGraph(attributePaths = "merchant")
    List<PaymentOrder> findAllByOrderByCreatedAtDescIdDesc();
}
