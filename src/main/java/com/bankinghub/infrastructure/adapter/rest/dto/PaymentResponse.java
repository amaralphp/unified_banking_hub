package com.bankinghub.infrastructure.adapter.rest.dto;

import com.bankinghub.domain.entity.Transaction;

import java.time.Instant;
import java.util.UUID;

public record PaymentResponse(
    UUID transactionId,
    String accountId,
    String bankCode,
    String type,
    String amount,
    String currency,
    String status,
    String externalId,
    String errorMessage,
    Instant timestamp,
    Instant completedAt
) {
    public static PaymentResponse fromDomain(Transaction transaction) {
        return new PaymentResponse(
            transaction.id(),
            transaction.accountId(),
            transaction.bankCode(),
            transaction.type().name(),
            transaction.getAmountValue().toPlainString(),
            transaction.getCurrency(),
            transaction.getStatusName(),
            transaction.externalId(),
            transaction.errorMessage(),
            transaction.timestamp(),
            transaction.completedAt()
        );
    }
}
