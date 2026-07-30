package com.bankinghub.application.port.output;

import com.bankinghub.domain.entity.Transaction;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

public interface TransactionRepository {

    Mono<Transaction> save(Transaction transaction);

    Mono<Transaction> findById(UUID id);

    Flux<Transaction> findByAccountId(String accountId);

    Flux<Transaction> findByBankCode(String bankCode);

    Flux<Transaction> findAll();

    Mono<Void> deleteById(UUID id);
}
