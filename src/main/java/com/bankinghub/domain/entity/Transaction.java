package com.bankinghub.domain.entity;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record Transaction(
    UUID id,
    String accountId,
    String bankCode,
    TransactionType type,
    Money amount,
    String description,
    Instant timestamp,
    TransactionStatus status,
    String externalId,
    String targetAgency,
    String targetAccount,
    String targetDigit,
    String errorMessage,
    Instant completedAt
) {
    public Transaction {
        Objects.requireNonNull(id, "id must not be null");
        Objects.requireNonNull(accountId, "accountId must not be null");
        Objects.requireNonNull(bankCode, "bankCode must not be null");
        Objects.requireNonNull(type, "type must not be null");
        Objects.requireNonNull(amount, "amount must not be null");
        Objects.requireNonNull(status, "status must not be null");
    }

    public static TransactionBuilder builder() {
        return new TransactionBuilder();
    }

    public Transaction withStatus(TransactionStatus newStatus) {
        return new Transaction(
            id, accountId, bankCode, type, amount, description,
            timestamp, newStatus, externalId, targetAgency,
            targetAccount, targetDigit, errorMessage, completedAt
        );
    }

    public Transaction withExternalId(String extId) {
        return new Transaction(
            id, accountId, bankCode, type, amount, description,
            timestamp, status, extId, targetAgency,
            targetAccount, targetDigit, errorMessage, completedAt
        );
    }

    public Transaction withCompletedAt(Instant completed) {
        return new Transaction(
            id, accountId, bankCode, type, amount, description,
            timestamp, status, externalId, targetAgency,
            targetAccount, targetDigit, errorMessage, completed
        );
    }

    public Transaction withErrorMessage(String error) {
        return new Transaction(
            id, accountId, bankCode, type, amount, description,
            timestamp, status, externalId, targetAgency,
            targetAccount, targetDigit, error, completedAt
        );
    }

    public BigDecimal getAmountValue() {
        return amount.amount();
    }

    public String getCurrency() {
        return amount.currency();
    }

    public String getStatusName() {
        return status.name();
    }

    public static class TransactionBuilder {
        private UUID id;
        private String accountId;
        private String bankCode;
        private TransactionType type;
        private Money amount;
        private String description;
        private Instant timestamp;
        private TransactionStatus status;
        private String externalId;
        private String targetAgency;
        private String targetAccount;
        private String targetDigit;
        private String errorMessage;
        private Instant completedAt;

        TransactionBuilder() {}

        public TransactionBuilder id(UUID id) { this.id = id; return this; }
        public TransactionBuilder accountId(String accountId) { this.accountId = accountId; return this; }
        public TransactionBuilder bankCode(String bankCode) { this.bankCode = bankCode; return this; }
        public TransactionBuilder type(TransactionType type) { this.type = type; return this; }
        public TransactionBuilder amount(Money amount) { this.amount = amount; return this; }
        public TransactionBuilder description(String description) { this.description = description; return this; }
        public TransactionBuilder timestamp(Instant timestamp) { this.timestamp = timestamp; return this; }
        public TransactionBuilder status(TransactionStatus status) { this.status = status; return this; }
        public TransactionBuilder externalId(String externalId) { this.externalId = externalId; return this; }
        public TransactionBuilder targetAgency(String targetAgency) { this.targetAgency = targetAgency; return this; }
        public TransactionBuilder targetAccount(String targetAccount) { this.targetAccount = targetAccount; return this; }
        public TransactionBuilder targetDigit(String targetDigit) { this.targetDigit = targetDigit; return this; }
        public TransactionBuilder errorMessage(String errorMessage) { this.errorMessage = errorMessage; return this; }
        public TransactionBuilder completedAt(Instant completedAt) { this.completedAt = completedAt; return this; }

        public Transaction build() {
            if (id == null) id = UUID.randomUUID();
            if (timestamp == null) timestamp = Instant.now();
            if (status == null) status = new TransactionStatus.Pending();
            return new Transaction(id, accountId, bankCode, type, amount, description,
                timestamp, status, externalId, targetAgency, targetAccount,
                targetDigit, errorMessage, completedAt);
        }
    }
}
