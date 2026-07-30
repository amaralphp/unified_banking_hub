package com.bankinghub.infrastructure.adapter.persistence;

import com.bankinghub.application.port.output.BankAccountRepository;
import com.bankinghub.domain.entity.BankAccount;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.util.UUID;

@Component
public class BankAccountRepositoryAdapter implements BankAccountRepository {

    private final BankAccountJpaRepository jpaRepository;

    public BankAccountRepositoryAdapter(BankAccountJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Mono<BankAccount> save(BankAccount account) {
        return Mono.fromCallable(() -> {
                var entity = BankAccountEntity.fromDomain(account);
                var saved = jpaRepository.save(entity);
                return saved.toDomain();
            })
            .subscribeOn(Schedulers.boundedElastic());
    }

    @Override
    public Mono<BankAccount> findById(UUID id) {
        return Mono.fromCallable(() -> jpaRepository.findById(id)
                .map(BankAccountEntity::toDomain)
                .orElse(null))
            .subscribeOn(Schedulers.boundedElastic());
    }

    @Override
    public Mono<BankAccount> findByAccountNumber(String bankCode, String agency, String accountNumber, String digit) {
        return Mono.fromCallable(() -> jpaRepository
                .findByBankCodeAndAgencyAndAccountNumberAndDigit(bankCode, agency, accountNumber, digit)
                .map(BankAccountEntity::toDomain)
                .orElse(null))
            .subscribeOn(Schedulers.boundedElastic());
    }

    @Override
    public Flux<BankAccount> findByDocument(String document) {
        return Flux.defer(() -> Flux.fromIterable(
                jpaRepository.findByDocument(document)
                    .stream()
                    .map(BankAccountEntity::toDomain)
                    .toList()))
            .subscribeOn(Schedulers.boundedElastic());
    }

    @Override
    public Flux<BankAccount> findAll() {
        return Flux.defer(() -> Flux.fromIterable(
                jpaRepository.findAll()
                    .stream()
                    .map(BankAccountEntity::toDomain)
                    .toList()))
            .subscribeOn(Schedulers.boundedElastic());
    }
}
