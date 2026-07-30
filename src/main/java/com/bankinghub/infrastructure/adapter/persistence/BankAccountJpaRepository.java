package com.bankinghub.infrastructure.adapter.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface BankAccountJpaRepository extends JpaRepository<BankAccountEntity, UUID> {

    Optional<BankAccountEntity> findByBankCodeAndAgencyAndAccountNumberAndDigit(
        String bankCode, String agency, String accountNumber, String digit);

    List<BankAccountEntity> findByDocument(String document);

    List<BankAccountEntity> findByBankCode(String bankCode);

    List<BankAccountEntity> findByStatus(String status);
}
