package com.bankinghub.application.usecase;

import com.bankinghub.application.event.WebhookEvent;
import com.bankinghub.application.port.input.ReconcileTransactionUseCase;
import com.bankinghub.application.port.output.BankIntegrationPort;
import com.bankinghub.application.port.output.TransactionRepository;
import com.bankinghub.application.port.output.WebhookPublisher;
import com.bankinghub.domain.entity.Transaction;
import com.bankinghub.domain.entity.TransactionStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Service
public class ReconcileTransactionService implements ReconcileTransactionUseCase {

    private static final Logger log = LoggerFactory.getLogger(ReconcileTransactionService.class);

    private final TransactionRepository transactionRepository;
    private final Map<String, BankIntegrationPort> bankIntegrations;
    private final WebhookPublisher webhookPublisher;

    public ReconcileTransactionService(
            TransactionRepository transactionRepository,
            Map<String, BankIntegrationPort> bankIntegrations,
            WebhookPublisher webhookPublisher) {
        this.transactionRepository = transactionRepository;
        this.bankIntegrations = bankIntegrations;
        this.webhookPublisher = webhookPublisher;
    }

    @Override
    public Mono<Transaction> reconcile(UUID transactionId) {
        log.info("Starting reconciliation for transaction: {}", transactionId);

        return transactionRepository.findById(transactionId)
            .switchIfEmpty(Mono.error(new IllegalArgumentException("Transaction not found: " + transactionId)))
            .flatMap(this::reconcileWithBank)
            .flatMap(reconciled -> {
                var event = WebhookEvent.fromReconciliation(
                    reconciled.id(), reconciled.accountId(),
                    reconciled.bankCode(), reconciled.getStatusName());
                return webhookPublisher.publish(event).thenReturn(reconciled);
            })
            .doOnSuccess(t -> log.info("Reconciliation completed for transaction {}: status={}", t.id(), t.getStatusName()))
            .doOnError(e -> log.error("Reconciliation failed for transaction {}: {}", transactionId, e.getMessage()));
    }

    private Mono<Transaction> reconcileWithBank(Transaction transaction) {
        var integration = bankIntegrations.get(transaction.bankCode());
        if (integration == null) {
            log.warn("No bank integration found for code: {}, marking as reconciled locally", transaction.bankCode());
            var reconciled = transaction.withStatus(
                new TransactionStatus.Reconciled(Instant.now(), "No bank integration available"));
            return transactionRepository.save(reconciled);
        }

        return integration.reconcile(transaction)
            .flatMap(bankResult -> {
                var localStatus = transaction.getStatusName();
                var bankStatus = bankResult.getStatusName();

                log.info("Reconciliation comparison for {}: local={}, bank={}",
                    transaction.id(), localStatus, bankStatus);

                if ("CONFIRMED".equals(bankStatus) || "RECONCILED".equals(bankStatus)) {
                    var reconciled = transaction
                        .withExternalId(bankResult.externalId())
                        .withStatus(new TransactionStatus.Reconciled(Instant.now(), "Matched with bank"));
                    return transactionRepository.save(reconciled);
                }

                if ("FAILED".equals(bankStatus) && !"FAILED".equals(localStatus)) {
                    var updated = transaction
                        .withErrorMessage("Bank reported failure during reconciliation")
                        .withStatus(new TransactionStatus.Failed("Bank reported failure", "BANK_FAILURE"));
                    return transactionRepository.save(updated);
                }

                var reconciled = transaction.withStatus(
                    new TransactionStatus.Reconciled(Instant.now(), "Status: local=" + localStatus + ", bank=" + bankStatus));
                return transactionRepository.save(reconciled);
            })
            .onErrorResume(error -> {
                log.error("Bank reconciliation failed for {}: {}", transaction.id(), error.getMessage());
                var saved = transaction.withStatus(
                    new TransactionStatus.Reconciled(Instant.now(), "Reconciliation attempted with error: " + error.getMessage()));
                return transactionRepository.save(saved);
            });
    }
}
