package com.reitta.reconciliation.dto;

import com.reitta.reconciliation.entity.PaymentProvider;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PaymentWebhookRequest(
        @NotBlank @Size(max = 255) String operationCode,
        @NotNull PaymentProvider provider,
        @NotNull @Positive @Digits(integer = 8, fraction = 2) BigDecimal amount,
        @NotBlank @Size(max = 255) String senderName,
        @Size(max = 48) String orderCode,
        @NotNull LocalDateTime transactionDate
) {
}
