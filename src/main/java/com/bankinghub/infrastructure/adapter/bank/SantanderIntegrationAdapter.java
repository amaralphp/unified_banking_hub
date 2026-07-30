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
public class SantanderIntegrationAdapter implements BankIntegrationPort {

    private static final Logger log = LoggerFactory.getLogger(SantanderIntegrationAdapter.class);

    private final WebClient webClient;

    public SantanderIntegrationAdapter(
            WebClient.Builder webClientBuilder,
            @Value("${bank.santander.base-url:https://api.santander.com.br}") String baseUrl,
            @Value("${bank.santander.api-key:san-api-key}") String apiKey) {
        this.webClient = webClientBuilder
            .baseUrl(baseUrl)
            .defaultHeader("X-API-Key", apiKey)
            .defaultHeader("Content-Type", "application/json")
            .build();
    }

    @Override
    public String getBankCode() {
        return "SANTANDER";
    }

    @Override
    public Mono<Transaction> sendPayment(Transaction transaction) {
        log.info("Santander: sending payment transactionId={}, amount={}, targetAccount={}",
            transaction.id(), transaction.getAmountValue(), transaction.targetAccount());

        return webClient.post()
            .uri("/api/v1/pagamentos/transferencias")
            .bodyValue(buildPaymentRequest(transaction))
            .retrieve()
            .bodyToMono(SantanderPaymentResponse.class)
            .map(response -> transaction
                .withExternalId(response.idTransaction() != null ? response.idTransaction() : UUID.randomUUID().toString())
                .withStatus(new TransactionStatus.Confirmed(Instant.now(), response.idTransaction()))
                .withCompletedAt(Instant.now()))
            .doOnSuccess(t -> log.info("Santander payment successful: transactionId={}, externalId={}",
                t.id(), t.externalId()))
            .doOnError(e -> log.error("Santander payment failed: {}", e.getMessage()))
            .onErrorResume(e -> {
                var failed = transaction
                    .withExternalId(UUID.randomUUID().toString())
                    .withStatus(new TransactionStatus.Failed(e.getMessage(), "SANTANDER_ERROR"))
                    .withErrorMessage(e.getMessage())
                    .withCompletedAt(Instant.now());
                return Mono.just(failed);
            });
    }

    @Override
    public Mono<Money> getBalance(BankAccount account) {
        log.info("Santander: getting balance for account={}", account.getFormattedAccount());

        return webClient.get()
            .uri("/api/v1/contas/{agency}/{account}/saldo", account.agency(), account.accountNumber())
            .retrieve()
            .bodyToMono(SantanderBalanceResponse.class)
            .map(response -> Money.of(response.saldo() != null ? response.saldo() : BigDecimal.ZERO))
            .defaultIfEmpty(Money.of(BigDecimal.ZERO))
            .doOnSuccess(b -> log.info("Santander balance retrieved: {}", b))
            .doOnError(e -> log.error("Santander balance failed: {}", e.getMessage()))
            .onErrorReturn(Money.of(BigDecimal.ZERO));
    }

    @Override
    public Mono<Transaction> reconcile(Transaction transaction) {
        log.info("Santander: reconciling transactionId={}, externalId={}",
            transaction.id(), transaction.externalId());

        if (transaction.externalId() == null) {
            log.warn("Santander: no externalId for transaction {}, cannot reconcile", transaction.id());
            return Mono.just(transaction.withStatus(
                new TransactionStatus.Reconciled(Instant.now(), "No externalId for reconciliation")));
        }

        return webClient.get()
            .uri("/api/v1/transacoes/{externalId}", transaction.externalId())
            .retrieve()
            .bodyToMono(SantanderTransactionStatusResponse.class)
            .map(response -> {
                var bankStatus = mapStatus(response.status());
                return transaction.withStatus(bankStatus)
                    .withCompletedAt(Instant.now());
            })
            .doOnSuccess(t -> log.info("Santander reconciliation result: status={}", t.getStatusName()))
            .doOnError(e -> log.error("Santander reconciliation failed: {}", e.getMessage()))
            .onErrorReturn(transaction.withStatus(
                new TransactionStatus.Reconciled(Instant.now(), "Reconciliation attempted with error")));
    }

    private Object buildPaymentRequest(Transaction transaction) {
        return new SantanderPaymentRequest(
            transaction.id().toString(),
            transaction.targetAgency(),
            transaction.targetAccount(),
            transaction.getAmountValue(),
            transaction.type().name(),
            transaction.description()
        );
    }

    private TransactionStatus mapStatus(String status) {
        if (status == null) return new TransactionStatus.Pending();
        return switch (status.toUpperCase()) {
            case "CONFIRMADO", "LIQUIDADO", "CONFIRMED" -> new TransactionStatus.Confirmed(Instant.now(), null);
            case "REJEITADO", "FALHOU", "RECUSADO" -> new TransactionStatus.Failed("Bank rejected", "BANK_REJECT");
            case "CANCELADO" -> new TransactionStatus.Cancelled("Cancelled by bank", Instant.now());
            default -> new TransactionStatus.Pending();
        };
    }

    private record SantanderPaymentRequest(
        String idempotencyKey,
        String agency,
        String accountNumber,
        BigDecimal amount,
        String type,
        String description
    ) {}

    private record SantanderPaymentResponse(
        String idTransaction,
        String status,
        String message
    ) {}

    private record SantanderBalanceResponse(
        BigDecimal saldo,
        String moeda,
        Instant dataConsulta
    ) {}

    private record SantanderTransactionStatusResponse(
        String idTransaction,
        String status,
        String descricao
    ) {}
}
