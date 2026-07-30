package com.bankinghub.application.event;

import com.bankinghub.domain.entity.Transaction;

import java.time.Instant;
import java.util.UUID;

public record TransactionCompletedEvent(
    UUID eventId,
    UUID transactionId,
    String accountId,
    String bankCode,
    String status,
    String externalId,
    String errorMessage,
    Instant occurredAt
) {
    public TransactionCompletedEvent(Transaction transaction) {
        this(
            UUID.randomUUID(),
            transaction.id(),
            transaction.accountId(),
            transaction.bankCode(),
            transaction.getStatusName(),
            transaction.externalId(),
            transaction.errorMessage(),
            Instant.now()
        );
    }
}
