package com.bankinghub.application.port.input;

import com.bankinghub.domain.entity.Money;
import com.bankinghub.domain.entity.Transaction;
import com.bankinghub.domain.entity.TransactionType;
import reactor.core.publisher.Mono;

public interface ExecutePaymentUseCase {

    Mono<Transaction> execute(PaymentCommand command);

    record PaymentCommand(
        String accountId,
        String bankCode,
        Money amount,
        TransactionType type,
        String description,
        String targetAgency,
        String targetAccount,
        String targetDigit
    ) {}
}
