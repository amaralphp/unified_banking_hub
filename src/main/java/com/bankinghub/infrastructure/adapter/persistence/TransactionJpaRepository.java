package com.bankinghub.infrastructure.adapter.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface TransactionJpaRepository extends JpaRepository<TransactionEntity, UUID> {

    List<TransactionEntity> findByAccountIdOrderByCreatedAtDesc(String accountId);

    List<TransactionEntity> findByBankCodeOrderByCreatedAtDesc(String bankCode);

    List<TransactionEntity> findByStatus(String status);

    List<TransactionEntity> findByExternalId(String externalId);

    long countByBankCodeAndStatus(String bankCode, String status);
}
