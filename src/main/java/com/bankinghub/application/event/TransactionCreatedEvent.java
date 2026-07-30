package com.bankinghub.application.event;

import com.bankinghub.domain.entity.Transaction;

import java.time.Instant;
import java.util.UUID;

public record TransactionCreatedEvent(
    UUID eventId,
    UUID transactionId,
    String accountId,
    String bankCode,
    String type,
    String amount,
    String currency,
    String description,
    Instant occurredAt
) {
    public TransactionCreatedEvent(Transaction transaction) {
        this(
            UUID.randomUUID(),
            transaction.id(),
            transaction.accountId(),
            transaction.bankCode(),
            transaction.type().name(),
            transaction.amount().amount().toPlainString(),
            transaction.amount().currency(),
            transaction.description(),
            Instant.now()
        );
    }
}
