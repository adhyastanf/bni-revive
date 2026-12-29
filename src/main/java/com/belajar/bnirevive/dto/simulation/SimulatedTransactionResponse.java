package com.belajar.bnirevive.dto.simulation;

import com.belajar.bnirevive.entity.QrisTransaction;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record SimulatedTransactionResponse(
        Long transactionId,
        Long merchantId,
        String transactionRef,
        BigDecimal transactionAmount,
        String transactionStatus,
        LocalDateTime transactionAt
) {
    public static SimulatedTransactionResponse from(QrisTransaction transaction) {
        return new SimulatedTransactionResponse(transaction.getId(),
                transaction.getMerchant().getMerchantId(), transaction.getTransactionRef(),
                transaction.getTransactionAmount(), transaction.getTransactionStatus(), transaction.getTransactionAt());
    }
}
