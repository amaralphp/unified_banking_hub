package com.bankinghub.application.port.output;

import com.bankinghub.domain.entity.BankAccount;
import com.bankinghub.domain.entity.Money;
import com.bankinghub.domain.entity.Transaction;
import reactor.core.publisher.Mono;

public interface BankIntegrationPort {

    String getBankCode();

    Mono<Transaction> sendPayment(Transaction transaction);

    Mono<Money> getBalance(BankAccount account);

    Mono<Transaction> reconcile(Transaction transaction);
}
