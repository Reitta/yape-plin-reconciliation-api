package com.reitta.reconciliation.dto;

import com.reitta.reconciliation.entity.OrderStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record OrderResponse(
        Long id,
        String orderCode,
        String merchantRuc,
        String customerName,
        BigDecimal expectedAmount,
        String currency,
        OrderStatus status,
        LocalDateTime createdAt,
        LocalDateTime paidAt
) {
}
