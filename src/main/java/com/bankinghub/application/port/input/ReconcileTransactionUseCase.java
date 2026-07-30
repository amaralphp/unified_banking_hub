package com.bankinghub.application.port.input;

import com.bankinghub.domain.entity.Transaction;
import reactor.core.publisher.Mono;

import java.util.UUID;

public interface ReconcileTransactionUseCase {

    Mono<Transaction> reconcile(UUID transactionId);
}
