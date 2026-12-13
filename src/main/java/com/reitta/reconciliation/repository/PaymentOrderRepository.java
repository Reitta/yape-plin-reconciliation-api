package com.reitta.reconciliation.repository;

import com.reitta.reconciliation.entity.OrderStatus;
import com.reitta.reconciliation.entity.PaymentOrder;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PaymentOrderRepository extends JpaRepository<PaymentOrder, Long> {
    Optional<PaymentOrder> findByOrderCode(String orderCode);

    @EntityGraph(attributePaths = "merchant")
    List<PaymentOrder> findByStatusOrderByCreatedAtDescIdDesc(OrderStatus status);

    @EntityGraph(attributePaths = "merchant")
    List<PaymentOrder> findAllByOrderByCreatedAtDescIdDesc();
}
