package com.bankinghub.infrastructure.adapter.persistence;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "transactions")
public class TransactionEntity {

    @Id
    private UUID id;

    @Column(name = "account_id", nullable = false, length = 50)
    private String accountId;

    @Column(name = "bank_code", nullable = false, length = 20)
    private String bankCode;

    @Column(name = "type", nullable = false, length = 20)
    @Enumerated(EnumType.STRING)
    private com.bankinghub.domain.entity.TransactionType type;

    @Column(name = "amount", nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(name = "currency", nullable = false, length = 3)
    private String currency;

    @Column(name = "description", length = 500)
    private String description;

    @Column(name = "status", nullable = false, length = 20)
    private String status;

    @Column(name = "external_id", length = 100)
    private String externalId;

    @Column(name = "target_agency", length = 10)
    private String targetAgency;

    @Column(name = "target_account", length = 20)
    private String targetAccount;

    @Column(name = "target_digit", length = 5)
    private String targetDigit;

    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;

    @Column(name = "completed_at")
    private Instant completedAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public TransactionEntity() {}

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public String getAccountId() { return accountId; }
    public void setAccountId(String accountId) { this.accountId = accountId; }
    public String getBankCode() { return bankCode; }
    public void setBankCode(String bankCode) { this.bankCode = bankCode; }
    public com.bankinghub.domain.entity.TransactionType getType() { return type; }
    public void setType(com.bankinghub.domain.entity.TransactionType type) { this.type = type; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getExternalId() { return externalId; }
    public void setExternalId(String externalId) { this.externalId = externalId; }
    public String getTargetAgency() { return targetAgency; }
    public void setTargetAgency(String targetAgency) { this.targetAgency = targetAgency; }
    public String getTargetAccount() { return targetAccount; }
    public void setTargetAccount(String targetAccount) { this.targetAccount = targetAccount; }
    public String getTargetDigit() { return targetDigit; }
    public void setTargetDigit(String targetDigit) { this.targetDigit = targetDigit; }
    public String getErrorMessage() { return errorMessage; }
    public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }
    public Instant getCompletedAt() { return completedAt; }
    public void setCompletedAt(Instant completedAt) { this.completedAt = completedAt; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }

    @PrePersist
    protected void onCreate() {
        createdAt = Instant.now();
        updatedAt = Instant.now();
        if (status == null) status = "PENDING";
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }

    public com.bankinghub.domain.entity.Transaction toDomain() {
        return new com.bankinghub.domain.entity.Transaction(
            id, accountId, bankCode, type,
            new com.bankinghub.domain.entity.Money(amount, currency),
            description, createdAt,
            com.bankinghub.domain.entity.TransactionStatus.fromString(status),
            externalId, targetAgency, targetAccount, targetDigit,
            errorMessage, completedAt
        );
    }

    public static TransactionEntity fromDomain(com.bankinghub.domain.entity.Transaction transaction) {
        var entity = new TransactionEntity();
        entity.setId(transaction.id());
        entity.setAccountId(transaction.accountId());
        entity.setBankCode(transaction.bankCode());
        entity.setType(transaction.type());
        entity.setAmount(transaction.amount().amount());
        entity.setCurrency(transaction.amount().currency());
        entity.setDescription(transaction.description());
        entity.setStatus(transaction.getStatusName());
        entity.setExternalId(transaction.externalId());
        entity.setTargetAgency(transaction.targetAgency());
        entity.setTargetAccount(transaction.targetAccount());
        entity.setTargetDigit(transaction.targetDigit());
        entity.setErrorMessage(transaction.errorMessage());
        entity.setCompletedAt(transaction.completedAt());
        entity.setCreatedAt(transaction.timestamp() != null ? transaction.timestamp() : Instant.now());
        entity.setUpdatedAt(Instant.now());
        return entity;
    }
}
