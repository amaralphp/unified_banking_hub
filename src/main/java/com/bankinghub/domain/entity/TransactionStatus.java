package com.bankinghub.domain.entity;

import java.time.Instant;

public sealed interface TransactionStatus {

    record Pending() implements TransactionStatus {}

    record Confirmed(Instant confirmedAt, String externalId) implements TransactionStatus {}

    record Failed(String reason, String errorCode) implements TransactionStatus {}

    record Cancelled(String reason, Instant cancelledAt) implements TransactionStatus {}

    record Reconciled(Instant reconciledAt, String details) implements TransactionStatus {}

    default String name() {
        return switch (this) {
            case Pending _ -> "PENDING";
            case Confirmed _ -> "CONFIRMED";
            case Failed _ -> "FAILED";
            case Cancelled _ -> "CANCELLED";
            case Reconciled _ -> "RECONCILED";
        };
    }

    static TransactionStatus fromString(String status) {
        return switch (status.toUpperCase()) {
            case "PENDING" -> new Pending();
            case "CONFIRMED" -> new Confirmed(Instant.now(), null);
            case "FAILED" -> new Failed("", "");
            case "CANCELLED" -> new Cancelled("", Instant.now());
            case "RECONCILED" -> new Reconciled(Instant.now(), "");
            default -> throw new IllegalArgumentException("Unknown status: " + status);
        };
    }
}
