package com.belajar.bnirevive.dto.merchant;

import com.belajar.bnirevive.entity.QrisTransaction;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record MerchantPortalTransactionResponse(
        Long transactionId,
        String transactionRef,
        BigDecimal transactionAmount,
        String transactionStatus,
        LocalDateTime transactionAt
) {
    public static MerchantPortalTransactionResponse from(QrisTransaction transaction) {
        return new MerchantPortalTransactionResponse(transaction.getId(), transaction.getTransactionRef(),
                transaction.getTransactionAmount(), transaction.getTransactionStatus(), transaction.getTransactionAt());
    }
}
