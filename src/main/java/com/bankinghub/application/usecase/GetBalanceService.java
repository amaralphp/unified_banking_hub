package com.bankinghub.application.usecase;

import com.bankinghub.application.port.input.GetBalanceUseCase;
import com.bankinghub.application.port.output.BankAccountRepository;
import com.bankinghub.application.port.output.BankIntegrationPort;
import com.bankinghub.domain.entity.Money;
import com.bankinghub.domain.service.BankFactory;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.reactor.circuitbreaker.operator.CircuitBreakerOperator;
import io.github.resilience4j.reactor.retry.RetryOperator;
import io.github.resilience4j.reactor.timelimiter.TimeLimiterOperator;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.timelimiter.TimeLimiter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.util.Map;

@Service
public class GetBalanceService implements GetBalanceUseCase {

    private static final Logger log = LoggerFactory.getLogger(GetBalanceService.class);

    private final BankAccountRepository bankAccountRepository;
    private final Map<String, BankIntegrationPort> bankIntegrations;
    private final Map<String, CircuitBreaker> circuitBreakers;
    private final Map<String, Retry> retries;
    private final Map<String, TimeLimiter> timeLimiters;

    public GetBalanceService(
            BankAccountRepository bankAccountRepository,
            Map<String, BankIntegrationPort> bankIntegrations,
            Map<String, CircuitBreaker> circuitBreakers,
            Map<String, Retry> retries,
            Map<String, TimeLimiter> timeLimiters) {
        this.bankAccountRepository = bankAccountRepository;
        this.bankIntegrations = bankIntegrations;
        this.circuitBreakers = circuitBreakers;
        this.retries = retries;
        this.timeLimiters = timeLimiters;
    }

    @Override
    public Mono<Money> getBalance(String accountId, String bankCode) {
        var bank = BankFactory.getBank(bankCode);
        var cbName = bank.circuitBreakerName();

        var integration = bankIntegrations.get(bank.code());
        if (integration == null) {
            return Mono.error(new IllegalArgumentException("No integration found for bank: " + bank.code()));
        }

        var circuitBreaker = circuitBreakers.get(cbName);
        var retry = retries.get(cbName);
        var timeLimiter = timeLimiters.get(cbName);

        log.info("Getting balance: accountId={}, bankCode={}", accountId, bankCode);

        return findAccount(accountId, bankCode)
            .flatMap(account -> {
                var balanceMono = integration.getBalance(account)
                    .subscribeOn(Schedulers.boundedElastic());

                if (timeLimiter != null) {
                    balanceMono = balanceMono.transformDeferred(TimeLimiterOperator.of(timeLimiter));
                }
                if (circuitBreaker != null) {
                    balanceMono = balanceMono.transformDeferred(CircuitBreakerOperator.of(circuitBreaker));
                }
                if (retry != null) {
                    balanceMono = balanceMono.transformDeferred(RetryOperator.of(retry));
                }

                return balanceMono;
            })
            .doOnSuccess(balance -> log.info("Balance retrieved for account {}: {}", accountId, balance))
            .doOnError(error -> log.error("Failed to get balance for account {}: {}", accountId, error.getMessage()));
    }

    private Mono<com.bankinghub.domain.entity.BankAccount> findAccount(String accountId, String bankCode) {
        return bankAccountRepository.findByDocument(accountId)
            .filter(acc -> acc.bankCode().equals(bankCode))
            .next()
            .switchIfEmpty(Mono.fromCallable(() ->
                com.bankinghub.domain.entity.BankAccount.builder()
                    .bankCode(bankCode)
                    .agency("0001")
                    .accountNumber(accountId.replaceAll("[^0-9]", ""))
                    .digit("0")
                    .holderName("Account " + accountId)
                    .document(accountId)
                    .build()
            ));
    }
}
