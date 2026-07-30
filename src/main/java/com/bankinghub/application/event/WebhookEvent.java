package com.bankinghub.application.event;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record WebhookEvent(
    UUID eventId,
    String eventType,
    UUID transactionId,
    String accountId,
    String bankCode,
    String status,
    Map<String, Object> payload,
    Instant occurredAt
) {
    public static WebhookEvent fromTransactionCreated(TransactionCreatedEvent event) {
        return new WebhookEvent(
            UUID.randomUUID(),
            "TRANSACTION_CREATED",
            event.transactionId(),
            event.accountId(),
            event.bankCode(),
            "PENDING",
            Map.of(
                "type", event.type(),
                "amount", event.amount(),
                "currency", event.currency(),
                "description", event.description()
            ),
            event.occurredAt()
        );
    }

    public static WebhookEvent fromTransactionCompleted(TransactionCompletedEvent event) {
        return new WebhookEvent(
            UUID.randomUUID(),
            "TRANSACTION_COMPLETED",
            event.transactionId(),
            event.accountId(),
            event.bankCode(),
            event.status(),
            Map.of(
                "externalId", event.externalId() != null ? event.externalId() : "",
                "errorMessage", event.errorMessage() != null ? event.errorMessage() : ""
            ),
            event.occurredAt()
        );
    }

    public static WebhookEvent fromReconciliation(UUID transactionId, String accountId, String bankCode, String status) {
        return new WebhookEvent(
            UUID.randomUUID(),
            "TRANSACTION_RECONCILED",
            transactionId,
            accountId,
            bankCode,
            status,
            Map.of("reconciledAt", Instant.now().toString()),
            Instant.now()
        );
    }
}
