package com.bankinghub.application.port.input;

import com.bankinghub.domain.entity.Money;
import reactor.core.publisher.Mono;

public interface GetBalanceUseCase {

    Mono<Money> getBalance(String accountId, String bankCode);
}
