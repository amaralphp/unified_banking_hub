package com.bankinghub.infrastructure.adapter.persistence;

import com.bankinghub.application.port.output.TransactionRepository;
import com.bankinghub.domain.entity.Transaction;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.util.UUID;

@Component
public class TransactionRepositoryAdapter implements TransactionRepository {

    private final TransactionJpaRepository jpaRepository;

    public TransactionRepositoryAdapter(TransactionJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Mono<Transaction> save(Transaction transaction) {
        return Mono.fromCallable(() -> {
                var entity = TransactionEntity.fromDomain(transaction);
                var saved = jpaRepository.save(entity);
                return saved.toDomain();
            })
            .subscribeOn(Schedulers.boundedElastic());
    }

    @Override
    public Mono<Transaction> findById(UUID id) {
        return Mono.fromCallable(() -> jpaRepository.findById(id)
                .map(TransactionEntity::toDomain)
                .orElse(null))
            .subscribeOn(Schedulers.boundedElastic());
    }

    @Override
    public Flux<Transaction> findByAccountId(String accountId) {
        return Flux.defer(() -> Flux.fromIterable(
                jpaRepository.findByAccountIdOrderByCreatedAtDesc(accountId)
                    .stream()
                    .map(TransactionEntity::toDomain)
                    .toList()))
            .subscribeOn(Schedulers.boundedElastic());
    }

    @Override
    public Flux<Transaction> findByBankCode(String bankCode) {
        return Flux.defer(() -> Flux.fromIterable(
                jpaRepository.findByBankCodeOrderByCreatedAtDesc(bankCode)
                    .stream()
                    .map(TransactionEntity::toDomain)
                    .toList()))
            .subscribeOn(Schedulers.boundedElastic());
    }

    @Override
    public Flux<Transaction> findAll() {
        return Flux.defer(() -> Flux.fromIterable(
                jpaRepository.findAll()
                    .stream()
                    .map(TransactionEntity::toDomain)
                    .toList()))
            .subscribeOn(Schedulers.boundedElastic());
    }

    @Override
    public Mono<Void> deleteById(UUID id) {
        return Mono.fromRunnable(() -> jpaRepository.deleteById(id))
            .subscribeOn(Schedulers.boundedElastic())
            .then();
    }
}
