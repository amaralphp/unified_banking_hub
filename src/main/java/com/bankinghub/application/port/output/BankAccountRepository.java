package com.bankinghub.application.port.output;

import com.bankinghub.domain.entity.BankAccount;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

public interface BankAccountRepository {

    Mono<BankAccount> save(BankAccount account);

    Mono<BankAccount> findById(UUID id);

    Mono<BankAccount> findByAccountNumber(String bankCode, String agency, String accountNumber, String digit);

    Flux<BankAccount> findByDocument(String document);

    Flux<BankAccount> findAll();
}
