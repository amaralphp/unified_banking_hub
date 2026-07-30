package com.bankinghub.infrastructure.adapter.bank;

import com.bankinghub.application.port.output.BankIntegrationPort;
import com.bankinghub.domain.entity.BankAccount;
import com.bankinghub.domain.entity.Money;
import com.bankinghub.domain.entity.Transaction;
import com.bankinghub.domain.entity.TransactionStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Component
public class BradescoIntegrationAdapter implements BankIntegrationPort {

    private static final Logger log = LoggerFactory.getLogger(BradescoIntegrationAdapter.class);

    private final WebClient webClient;

    public BradescoIntegrationAdapter(
            WebClient.Builder webClientBuilder,
            @Value("${bank.bradesco.base-url:https://api.bradesco.com.br}") String baseUrl,
            @Value("${bank.bradesco.api-key:bradesco-api-key}") String apiKey) {
        this.webClient = webClientBuilder
            .baseUrl(baseUrl)
            .defaultHeader("X-API-Key", apiKey)
            .defaultHeader("Content-Type", "application/json")
            .build();
    }

    @Override
    public String getBankCode() {
        return "BRADESCO";
    }

    @Override
    public Mono<Transaction> sendPayment(Transaction transaction) {
        log.info("Bradesco: sending payment transactionId={}, amount={}, targetAccount={}",
            transaction.id(), transaction.getAmountValue(), transaction.targetAccount());

        return webClient.post()
            .uri("/api/v1/transferencias")
            .bodyValue(buildPaymentRequest(transaction))
            .retrieve()
            .bodyToMono(BradescoPaymentResponse.class)
            .map(response -> transaction
                .withExternalId(response.transactionId() != null ? response.transactionId() : UUID.randomUUID().toString())
                .withStatus(new TransactionStatus.Confirmed(Instant.now(), response.transactionId()))
                .withCompletedAt(Instant.now()))
            .doOnSuccess(t -> log.info("Bradesco payment successful: transactionId={}, externalId={}",
                t.id(), t.externalId()))
            .doOnError(e -> log.error("Bradesco payment failed: {}", e.getMessage()))
            .onErrorResume(e -> {
                var failed = transaction
                    .withExternalId(UUID.randomUUID().toString())
                    .withStatus(new TransactionStatus.Failed(e.getMessage(), "BRADESCO_ERROR"))
                    .withErrorMessage(e.getMessage())
                    .withCompletedAt(Instant.now());
                return Mono.just(failed);
            });
    }

    @Override
    public Mono<Money> getBalance(BankAccount account) {
        log.info("Bradesco: getting balance for account={}", account.getFormattedAccount());

        return webClient.get()
            .uri("/api/v1/contas/{agency}/{account}/saldo", account.agency(), account.accountNumber())
            .retrieve()
            .bodyToMono(BradescoBalanceResponse.class)
            .map(response -> Money.of(response.availableBalance() != null ? response.availableBalance() : BigDecimal.ZERO))
            .defaultIfEmpty(Money.of(BigDecimal.ZERO))
            .doOnSuccess(b -> log.info("Bradesco balance retrieved: {}", b))
            .doOnError(e -> log.error("Bradesco balance failed: {}", e.getMessage()))
            .onErrorReturn(Money.of(BigDecimal.ZERO));
    }

    @Override
    public Mono<Transaction> reconcile(Transaction transaction) {
        log.info("Bradesco: reconciling transactionId={}, externalId={}",
            transaction.id(), transaction.externalId());

        if (transaction.externalId() == null) {
            log.warn("Bradesco: no externalId for transaction {}", transaction.id());
            return Mono.just(transaction.withStatus(
                new TransactionStatus.Reconciled(Instant.now(), "No externalId for reconciliation")));
        }

        return webClient.get()
            .uri("/api/v1/transacoes/{externalId}", transaction.externalId())
            .retrieve()
            .bodyToMono(BradescoTransactionStatusResponse.class)
            .map(response -> {
                var bankStatus = mapStatus(response.status());
                return transaction.withStatus(bankStatus).withCompletedAt(Instant.now());
            })
            .doOnSuccess(t -> log.info("Bradesco reconciliation result: status={}", t.getStatusName()))
            .doOnError(e -> log.error("Bradesco reconciliation failed: {}", e.getMessage()))
            .onErrorReturn(transaction.withStatus(
                new TransactionStatus.Reconciled(Instant.now(), "Reconciliation attempted with error")));
    }

    private Object buildPaymentRequest(Transaction transaction) {
        return new BradescoPaymentRequest(
            transaction.id().toString(),
            transaction.targetAgency(),
            transaction.targetAccount(),
            transaction.targetDigit(),
            transaction.getAmountValue(),
            transaction.type().name(),
            transaction.description()
        );
    }

    private TransactionStatus mapStatus(String status) {
        if (status == null) return new TransactionStatus.Pending();
        return switch (status.toUpperCase()) {
            case "CONFIRMED", "SETTLED", "COMPLETED" -> new TransactionStatus.Confirmed(Instant.now(), null);
            case "REJECTED", "FAILED", "ERROR" -> new TransactionStatus.Failed("Bank rejected", "BANK_REJECT");
            case "CANCELLED" -> new TransactionStatus.Cancelled("Cancelled by bank", Instant.now());
            default -> new TransactionStatus.Pending();
        };
    }

    private record BradescoPaymentRequest(
        String idempotencyKey,
        String agency,
        String account,
        String digit,
        BigDecimal amount,
        String type,
        String description
    ) {}

    private record BradescoPaymentResponse(
        String transactionId,
        String status,
        String message
    ) {}

    private record BradescoBalanceResponse(
        BigDecimal availableBalance,
        BigDecimal blockedBalance,
        Instant queryDate
    ) {}

    private record BradescoTransactionStatusResponse(
        String transactionId,
        String status,
        String description
    ) {}
}
