package com.belajar.bnirevive.dto.simulation;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record SimulateTransactionRequest(
        Long merchantId,
        @NotNull @DecimalMin("0.00") @Digits(integer = 13, fraction = 2) BigDecimal transactionAmount,
        @NotNull String transactionStatus,
        LocalDateTime transactionAt
) {
}
