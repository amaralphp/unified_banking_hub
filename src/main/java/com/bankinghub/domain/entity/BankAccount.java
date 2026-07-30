package com.bankinghub.domain.entity;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record BankAccount(
    UUID id,
    String bankCode,
    String agency,
    String accountNumber,
    String digit,
    AccountType accountType,
    String holderName,
    String document,
    AccountStatus status,
    Instant createdAt,
    Instant updatedAt
) {
    public BankAccount {
        Objects.requireNonNull(id, "id must not be null");
        Objects.requireNonNull(bankCode, "bankCode must not be null");
        Objects.requireNonNull(agency, "agency must not be null");
        Objects.requireNonNull(accountNumber, "accountNumber must not be null");
        Objects.requireNonNull(digit, "digit must not be null");
        Objects.requireNonNull(accountType, "accountType must not be null");
        Objects.requireNonNull(holderName, "holderName must not be null");
        Objects.requireNonNull(document, "document must not be null");
        Objects.requireNonNull(status, "status must not be null");
    }

    public static BankAccountBuilder builder() {
        return new BankAccountBuilder();
    }

    public boolean isActive() {
        return status == AccountStatus.ACTIVE;
    }

    public String getFormattedAccount() {
        return agency + "/" + accountNumber + "-" + digit;
    }

    public static class BankAccountBuilder {
        private UUID id;
        private String bankCode;
        private String agency;
        private String accountNumber;
        private String digit;
        private AccountType accountType;
        private String holderName;
        private String document;
        private AccountStatus status;
        private Instant createdAt;
        private Instant updatedAt;

        BankAccountBuilder() {}

        public BankAccountBuilder id(UUID id) { this.id = id; return this; }
        public BankAccountBuilder bankCode(String bankCode) { this.bankCode = bankCode; return this; }
        public BankAccountBuilder agency(String agency) { this.agency = agency; return this; }
        public BankAccountBuilder accountNumber(String accountNumber) { this.accountNumber = accountNumber; return this; }
        public BankAccountBuilder digit(String digit) { this.digit = digit; return this; }
        public BankAccountBuilder accountType(AccountType accountType) { this.accountType = accountType; return this; }
        public BankAccountBuilder holderName(String holderName) { this.holderName = holderName; return this; }
        public BankAccountBuilder document(String document) { this.document = document; return this; }
        public BankAccountBuilder status(AccountStatus status) { this.status = status; return this; }
        public BankAccountBuilder createdAt(Instant createdAt) { this.createdAt = createdAt; return this; }
        public BankAccountBuilder updatedAt(Instant updatedAt) { this.updatedAt = updatedAt; return this; }

        public BankAccount build() {
            if (id == null) id = UUID.randomUUID();
            if (status == null) status = AccountStatus.ACTIVE;
            var now = Instant.now();
            if (createdAt == null) createdAt = now;
            if (updatedAt == null) updatedAt = now;
            return new BankAccount(id, bankCode, agency, accountNumber, digit,
                accountType, holderName, document, status, createdAt, updatedAt);
        }
    }
}
