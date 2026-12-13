package com.reitta.reconciliation.service;

import com.reitta.reconciliation.dto.CreateOrderRequest;
import com.reitta.reconciliation.dto.OrderResponse;
import com.reitta.reconciliation.entity.Merchant;
import com.reitta.reconciliation.entity.OrderStatus;
import com.reitta.reconciliation.entity.PaymentOrder;
import com.reitta.reconciliation.exception.ResourceNotFoundException;
import com.reitta.reconciliation.repository.MerchantRepository;
import com.reitta.reconciliation.repository.PaymentOrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Year;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class OrderService {

    private final MerchantRepository merchants;
    private final PaymentOrderRepository orders;

    public OrderService(MerchantRepository merchants, PaymentOrderRepository orders) {
        this.merchants = merchants;
        this.orders = orders;
    }

    @Transactional
    public OrderResponse create(CreateOrderRequest request) {
        Merchant merchant = merchants.findByRuc(request.merchantRuc())
                .orElseThrow(() -> new ResourceNotFoundException("No se encontró el comercio."));
        String orderCode = "ORD-" + Year.now() + "-" + UUID.randomUUID();
        String currency = Objects.requireNonNullElse(request.currency(), "PEN");
        PaymentOrder order = new PaymentOrder(
                orderCode, merchant, request.customerName(), request.expectedAmount(), currency);
        return toResponse(orders.save(order));
    }

    public List<OrderResponse> list(OrderStatus status) {
        List<PaymentOrder> results = status == null
                ? orders.findAllByOrderByCreatedAtDescIdDesc()
                : orders.findByStatusOrderByCreatedAtDescIdDesc(status);
        return results.stream().map(OrderService::toResponse).toList();
    }

    public OrderResponse findByCode(String orderCode) {
        return orders.findByOrderCode(orderCode)
                .map(OrderService::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("No se encontró la orden."));
    }

    private static OrderResponse toResponse(PaymentOrder order) {
        return new OrderResponse(
                order.getId(),
                order.getOrderCode(),
                order.getMerchant().getRuc(),
                order.getCustomerName(),
                order.getExpectedAmount(),
                order.getCurrency(),
                order.getStatus(),
                order.getCreatedAt(),
                order.getPaidAt());
    }
}
