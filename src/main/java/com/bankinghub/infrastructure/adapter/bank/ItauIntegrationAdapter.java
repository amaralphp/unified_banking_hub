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
public class ItauIntegrationAdapter implements BankIntegrationPort {

    private static final Logger log = LoggerFactory.getLogger(ItauIntegrationAdapter.class);

    private final WebClient webClient;

    public ItauIntegrationAdapter(
            WebClient.Builder webClientBuilder,
            @Value("${bank.itau.base-url:https://api.itau.com.br}") String baseUrl,
            @Value("${bank.itau.api-key:itau-api-key}") String apiKey) {
        this.webClient = webClientBuilder
            .baseUrl(baseUrl)
            .defaultHeader("X-API-Key", apiKey)
            .defaultHeader("Content-Type", "application/json")
            .build();
    }

    @Override
    public String getBankCode() {
        return "ITAU";
    }

    @Override
    public Mono<Transaction> sendPayment(Transaction transaction) {
        log.info("Itau: sending payment transactionId={}, amount={}, targetAccount={}",
            transaction.id(), transaction.getAmountValue(), transaction.targetAccount());

        return webClient.post()
            .uri("/api/v2/pagamentos")
            .bodyValue(buildPaymentRequest(transaction))
            .retrieve()
            .bodyToMono(ItauPaymentResponse.class)
            .map(response -> transaction
                .withExternalId(response.codigoTransacao() != null ? response.codigoTransacao() : UUID.randomUUID().toString())
                .withStatus(new TransactionStatus.Confirmed(Instant.now(), response.codigoTransacao()))
                .withCompletedAt(Instant.now()))
            .doOnSuccess(t -> log.info("Itau payment successful: transactionId={}, externalId={}",
                t.id(), t.externalId()))
            .doOnError(e -> log.error("Itau payment failed: {}", e.getMessage()))
            .onErrorResume(e -> {
                var failed = transaction
                    .withExternalId(UUID.randomUUID().toString())
                    .withStatus(new TransactionStatus.Failed(e.getMessage(), "ITAU_ERROR"))
                    .withErrorMessage(e.getMessage())
                    .withCompletedAt(Instant.now());
                return Mono.just(failed);
            });
    }

    @Override
    public Mono<Money> getBalance(BankAccount account) {
        log.info("Itau: getting balance for account={}", account.getFormattedAccount());

        return webClient.get()
            .uri("/api/v2/contas/{agency}/{account}/saldo", account.agency(), account.accountNumber())
            .retrieve()
            .bodyToMono(ItauBalanceResponse.class)
            .map(response -> Money.of(response.saldoDisponivel() != null ? response.saldoDisponivel() : BigDecimal.ZERO))
            .defaultIfEmpty(Money.of(BigDecimal.ZERO))
            .doOnSuccess(b -> log.info("Itau balance retrieved: {}", b))
            .doOnError(e -> log.error("Itau balance failed: {}", e.getMessage()))
            .onErrorReturn(Money.of(BigDecimal.ZERO));
    }

    @Override
    public Mono<Transaction> reconcile(Transaction transaction) {
        log.info("Itau: reconciling transactionId={}, externalId={}",
            transaction.id(), transaction.externalId());

        if (transaction.externalId() == null) {
            log.warn("Itau: no externalId for transaction {}", transaction.id());
            return Mono.just(transaction.withStatus(
                new TransactionStatus.Reconciled(Instant.now(), "No externalId for reconciliation")));
        }

        return webClient.get()
            .uri("/api/v2/transacoes/{externalId}", transaction.externalId())
            .retrieve()
            .bodyToMono(ItauTransactionStatusResponse.class)
            .map(response -> {
                var bankStatus = mapStatus(response.situacao());
                return transaction.withStatus(bankStatus).withCompletedAt(Instant.now());
            })
            .doOnSuccess(t -> log.info("Itau reconciliation result: status={}", t.getStatusName()))
            .doOnError(e -> log.error("Itau reconciliation failed: {}", e.getMessage()))
            .onErrorReturn(transaction.withStatus(
                new TransactionStatus.Reconciled(Instant.now(), "Reconciliation attempted with error")));
    }

    private Object buildPaymentRequest(Transaction transaction) {
        return new ItauPaymentRequest(
            transaction.id().toString(),
            transaction.targetAgency(),
            transaction.targetAccount(),
            transaction.targetDigit(),
            transaction.getAmountValue(),
            transaction.type().name(),
            transaction.description()
        );
    }

    private TransactionStatus mapStatus(String situacao) {
        if (situacao == null) return new TransactionStatus.Pending();
        return switch (situacao.toUpperCase()) {
            case "EFETIVADO", "CONFIRMADO", "LIQUIDADO" -> new TransactionStatus.Confirmed(Instant.now(), null);
            case "REJEITADO", "ERRO", "FALHA" -> new TransactionStatus.Failed("Bank rejected", "BANK_REJECT");
            case "CANCELADO" -> new TransactionStatus.Cancelled("Cancelled by bank", Instant.now());
            default -> new TransactionStatus.Pending();
        };
    }

    private record ItauPaymentRequest(
        String idempotencyKey,
        String agencia,
        String conta,
        String digito,
        BigDecimal valor,
        String tipoTransacao,
        String descricao
    ) {}

    private record ItauPaymentResponse(
        String codigoTransacao,
        String status,
        String mensagem
    ) {}

    private record ItauBalanceResponse(
        BigDecimal saldoDisponivel,
        BigDecimal saldoBloqueado,
        Instant dataHora
    ) {}

    private record ItauTransactionStatusResponse(
        String codigoTransacao,
        String situacao,
        String descricao
    ) {}
}
