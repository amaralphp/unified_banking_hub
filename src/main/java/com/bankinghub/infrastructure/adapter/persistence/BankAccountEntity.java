package com.bankinghub.infrastructure.adapter.persistence;

import com.bankinghub.domain.entity.AccountStatus;
import com.bankinghub.domain.entity.AccountType;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "bank_accounts")
public class BankAccountEntity {

    @Id
    private UUID id;

    @Column(name = "bank_code", nullable = false, length = 20)
    private String bankCode;

    @Column(name = "agency", nullable = false, length = 10)
    private String agency;

    @Column(name = "account_number", nullable = false, length = 20)
    private String accountNumber;

    @Column(name = "digit", nullable = false, length = 5)
    private String digit;

    @Column(name = "account_type", nullable = false, length = 20)
    @Enumerated(EnumType.STRING)
    private AccountType accountType;

    @Column(name = "holder_name", nullable = false, length = 255)
    private String holderName;

    @Column(name = "document", nullable = false, length = 20)
    private String document;

    @Column(name = "status", nullable = false, length = 20)
    @Enumerated(EnumType.STRING)
    private AccountStatus status;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public BankAccountEntity() {}

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public String getBankCode() { return bankCode; }
    public void setBankCode(String bankCode) { this.bankCode = bankCode; }
    public String getAgency() { return agency; }
    public void setAgency(String agency) { this.agency = agency; }
    public String getAccountNumber() { return accountNumber; }
    public void setAccountNumber(String accountNumber) { this.accountNumber = accountNumber; }
    public String getDigit() { return digit; }
    public void setDigit(String digit) { this.digit = digit; }
    public AccountType getAccountType() { return accountType; }
    public void setAccountType(AccountType accountType) { this.accountType = accountType; }
    public String getHolderName() { return holderName; }
    public void setHolderName(String holderName) { this.holderName = holderName; }
    public String getDocument() { return document; }
    public void setDocument(String document) { this.document = document; }
    public AccountStatus getStatus() { return status; }
    public void setStatus(AccountStatus status) { this.status = status; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }

    @PrePersist
    protected void onCreate() {
        createdAt = Instant.now();
        updatedAt = Instant.now();
        if (status == null) status = AccountStatus.ACTIVE;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }

    public com.bankinghub.domain.entity.BankAccount toDomain() {
        return new com.bankinghub.domain.entity.BankAccount(
            id, bankCode, agency, accountNumber, digit,
            accountType, holderName, document, status, createdAt, updatedAt
        );
    }

    public static BankAccountEntity fromDomain(com.bankinghub.domain.entity.BankAccount account) {
        var entity = new BankAccountEntity();
        entity.setId(account.id());
        entity.setBankCode(account.bankCode());
        entity.setAgency(account.agency());
        entity.setAccountNumber(account.accountNumber());
        entity.setDigit(account.digit());
        entity.setAccountType(account.accountType());
        entity.setHolderName(account.holderName());
        entity.setDocument(account.document());
        entity.setStatus(account.status());
        entity.setCreatedAt(account.createdAt());
        entity.setUpdatedAt(account.updatedAt());
        return entity;
    }
}
