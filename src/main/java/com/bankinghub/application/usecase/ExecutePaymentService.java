package com.bankinghub.application.usecase;

import com.bankinghub.application.event.TransactionCreatedEvent;
import com.bankinghub.application.event.TransactionCompletedEvent;
import com.bankinghub.application.event.WebhookEvent;
import com.bankinghub.application.port.input.ExecutePaymentUseCase;
import com.bankinghub.application.port.output.BankAccountRepository;
import com.bankinghub.application.port.output.BankIntegrationPort;
import com.bankinghub.application.port.output.TransactionRepository;
import com.bankinghub.application.port.output.WebhookPublisher;
import com.bankinghub.domain.entity.*;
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

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class ExecutePaymentService implements ExecutePaymentUseCase {

    private static final Logger log = LoggerFactory.getLogger(ExecutePaymentService.class);

    private final TransactionRepository transactionRepository;
    private final BankAccountRepository bankAccountRepository;
    private final Map<String, BankIntegrationPort> bankIntegrations;
    private final WebhookPublisher webhookPublisher;
    private final Map<String, CircuitBreaker> circuitBreakers;
    private final Map<String, Retry> retries;
    private final Map<String, TimeLimiter> timeLimiters;

    public ExecutePaymentService(
            TransactionRepository transactionRepository,
            BankAccountRepository bankAccountRepository,
            Map<String, BankIntegrationPort> bankIntegrations,
            WebhookPublisher webhookPublisher,
            Map<String, CircuitBreaker> circuitBreakers,
            Map<String, Retry> retries,
            Map<String, TimeLimiter> timeLimiters) {
        this.transactionRepository = transactionRepository;
        this.bankAccountRepository = bankAccountRepository;
        this.bankIntegrations = bankIntegrations;
        this.webhookPublisher = webhookPublisher;
        this.circuitBreakers = circuitBreakers;
        this.retries = retries;
        this.timeLimiters = timeLimiters;
    }

    @Override
    public Mono<Transaction> execute(PaymentCommand command) {
        var bank = BankFactory.getBank(command.bankCode());
        var cbName = bank.circuitBreakerName();

        var integration = bankIntegrations.get(bank.code());
        if (integration == null) {
            return Mono.error(new IllegalArgumentException("No integration found for bank: " + bank.code()));
        }

        var circuitBreaker = circuitBreakers.get(cbName);
        var retry = retries.get(cbName);
        var timeLimiter = timeLimiters.get(cbName);

        log.info("Executing payment: accountId={}, bankCode={}, type={}, amount={}",
            command.accountId(), command.bankCode(), command.type(), command.amount());

        var transaction = Transaction.builder()
            .id(UUID.randomUUID())
            .accountId(command.accountId())
            .bankCode(command.bankCode())
            .type(command.type())
            .amount(command.amount())
            .description(command.description())
            .timestamp(Instant.now())
            .status(new TransactionStatus.Pending())
            .targetAgency(command.targetAgency())
            .targetAccount(command.targetAccount())
            .targetDigit(command.targetDigit())
            .build();

        var createdEvent = new TransactionCreatedEvent(transaction);

        return transactionRepository.save(transaction)
            .flatMap(saved -> publishWebhook(WebhookEvent.fromTransactionCreated(createdEvent)).thenReturn(saved))
            .flatMap(saved -> sendToBank(saved, integration, circuitBreaker, retry, timeLimiter))
            .flatMap(completed -> {
                var completedEvent = new TransactionCompletedEvent(completed);
                return publishWebhook(WebhookEvent.fromTransactionCompleted(completedEvent)).thenReturn(completed);
            })
            .onErrorResume(error -> {
                log.error("Payment failed for transaction {}: {}", transaction.id(), error.getMessage());
                var failed = transaction.withStatus(new TransactionStatus.Failed(error.getMessage(), "PAYMENT_ERROR"))
                    .withErrorMessage(error.getMessage());
                return transactionRepository.save(failed)
                    .flatMap(f -> {
                        var failedEvent = new TransactionCompletedEvent(f);
                        return publishWebhook(WebhookEvent.fromTransactionCompleted(failedEvent)).thenReturn(f);
                    });
            });
    }

    private Mono<Transaction> sendToBank(
            Transaction transaction,
            BankIntegrationPort integration,
            CircuitBreaker circuitBreaker,
            Retry retry,
            TimeLimiter timeLimiter) {

        Mono<Transaction> paymentMono = integration.sendPayment(transaction)
            .subscribeOn(Schedulers.boundedElastic());

        if (timeLimiter != null) {
            paymentMono = paymentMono.transformDeferred(TimeLimiterOperator.of(timeLimiter));
        }
        if (circuitBreaker != null) {
            paymentMono = paymentMono.transformDeferred(CircuitBreakerOperator.of(circuitBreaker));
        }
        if (retry != null) {
            paymentMono = paymentMono.transformDeferred(RetryOperator.of(retry));
        }

        return paymentMono
            .flatMap(bankResult -> {
                var confirmed = bankResult.withStatus(
                    new TransactionStatus.Confirmed(Instant.now(), bankResult.externalId()));
                return transactionRepository.save(confirmed);
            });
    }

    private Mono<Void> publishWebhook(WebhookEvent event) {
        return webhookPublisher.publish(event)
            .onErrorResume(e -> {
                log.warn("Failed to publish webhook event: {}", e.getMessage());
                return Mono.empty();
            });
    }
}
