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
public class BancoDoBrasilIntegrationAdapter implements BankIntegrationPort {

    private static final Logger log = LoggerFactory.getLogger(BancoDoBrasilIntegrationAdapter.class);

    private final WebClient webClient;

    public BancoDoBrasilIntegrationAdapter(
            WebClient.Builder webClientBuilder,
            @Value("${bank.bb.base-url:https://api.bb.com.br}") String baseUrl,
            @Value("${bank.bb.api-key:bb-api-key}") String apiKey) {
        this.webClient = webClientBuilder
            .baseUrl(baseUrl)
            .defaultHeader("X-API-Key", apiKey)
            .defaultHeader("Content-Type", "application/json")
            .build();
    }

    @Override
    public String getBankCode() {
        return "BANCO_DO_BRASIL";
    }

    @Override
    public Mono<Transaction> sendPayment(Transaction transaction) {
        log.info("Banco do Brasil: sending payment transactionId={}, amount={}, targetAccount={}",
            transaction.id(), transaction.getAmountValue(), transaction.targetAccount());

        return webClient.post()
            .uri("/api/v3/pagamentos/transferencias")
            .bodyValue(buildPaymentRequest(transaction))
            .retrieve()
            .bodyToMono(BBPaymentResponse.class)
            .map(response -> transaction
                .withExternalId(response.codigoTransacao() != null ? response.codigoTransacao() : UUID.randomUUID().toString())
                .withStatus(new TransactionStatus.Confirmed(Instant.now(), response.codigoTransacao()))
                .withCompletedAt(Instant.now()))
            .doOnSuccess(t -> log.info("Banco do Brasil payment successful: transactionId={}, externalId={}",
                t.id(), t.externalId()))
            .doOnError(e -> log.error("Banco do Brasil payment failed: {}", e.getMessage()))
            .onErrorResume(e -> {
                var failed = transaction
                    .withExternalId(UUID.randomUUID().toString())
                    .withStatus(new TransactionStatus.Failed(e.getMessage(), "BB_ERROR"))
                    .withErrorMessage(e.getMessage())
                    .withCompletedAt(Instant.now());
                return Mono.just(failed);
            });
    }

    @Override
    public Mono<Money> getBalance(BankAccount account) {
        log.info("Banco do Brasil: getting balance for account={}", account.getFormattedAccount());

        return webClient.get()
            .uri("/api/v3/contas/{agency}/{account}/saldo", account.agency(), account.accountNumber())
            .retrieve()
            .bodyToMono(BBBalanceResponse.class)
            .map(response -> Money.of(response.saldoContaCorrente() != null ? response.saldoContaCorrente() : BigDecimal.ZERO))
            .defaultIfEmpty(Money.of(BigDecimal.ZERO))
            .doOnSuccess(b -> log.info("Banco do Brasil balance retrieved: {}", b))
            .doOnError(e -> log.error("Banco do Brasil balance failed: {}", e.getMessage()))
            .onErrorReturn(Money.of(BigDecimal.ZERO));
    }

    @Override
    public Mono<Transaction> reconcile(Transaction transaction) {
        log.info("Banco do Brasil: reconciling transactionId={}, externalId={}",
            transaction.id(), transaction.externalId());

        if (transaction.externalId() == null) {
            log.warn("Banco do Brasil: no externalId for transaction {}", transaction.id());
            return Mono.just(transaction.withStatus(
                new TransactionStatus.Reconciled(Instant.now(), "No externalId for reconciliation")));
        }

        return webClient.get()
            .uri("/api/v3/transacoes/{externalId}", transaction.externalId())
            .retrieve()
            .bodyToMono(BBTransactionStatusResponse.class)
            .map(response -> {
                var bankStatus = mapStatus(response.situacao());
                return transaction.withStatus(bankStatus).withCompletedAt(Instant.now());
            })
            .doOnSuccess(t -> log.info("Banco do Brasil reconciliation result: status={}", t.getStatusName()))
            .doOnError(e -> log.error("Banco do Brasil reconciliation failed: {}", e.getMessage()))
            .onErrorReturn(transaction.withStatus(
                new TransactionStatus.Reconciled(Instant.now(), "Reconciliation attempted with error")));
    }

    private Object buildPaymentRequest(Transaction transaction) {
        return new BBPaymentRequest(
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
            case "REJEITADO", "COM_ERRO", "FALHA" -> new TransactionStatus.Failed("Bank rejected", "BANK_REJECT");
            case "CANCELADO" -> new TransactionStatus.Cancelled("Cancelled by bank", Instant.now());
            default -> new TransactionStatus.Pending();
        };
    }

    private record BBPaymentRequest(
        String idempotencyKey,
        String agencia,
        String conta,
        String digito,
        BigDecimal valor,
        String tipoOperacao,
        String descricao
    ) {}

    private record BBPaymentResponse(
        String codigoTransacao,
        String status,
        String mensagem
    ) {}

    private record BBBalanceResponse(
        BigDecimal saldoContaCorrente,
        BigDecimal saldoDisponivel,
        Instant dataHora
    ) {}

    private record BBTransactionStatusResponse(
        String codigoTransacao,
        String situacao,
        String descricao
    ) {}
}
