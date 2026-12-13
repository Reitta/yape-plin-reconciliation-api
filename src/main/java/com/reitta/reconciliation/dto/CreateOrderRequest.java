package com.reitta.reconciliation.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record CreateOrderRequest(
        @NotBlank @Pattern(regexp = "[0-9]{11}") String merchantRuc,
        @NotBlank @Size(max = 255) String customerName,
        @NotNull @Positive @Digits(integer = 8, fraction = 2) BigDecimal expectedAmount,
        @Pattern(regexp = "[A-Z]{3}") String currency
) {
}
