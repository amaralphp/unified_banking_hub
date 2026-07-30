package com.bankinghub.infrastructure.adapter.rest;

import com.bankinghub.application.port.input.ExecutePaymentUseCase;
import com.bankinghub.application.port.input.GetBalanceUseCase;
import com.bankinghub.application.port.input.ReconcileTransactionUseCase;
import com.bankinghub.application.port.output.TransactionRepository;
import com.bankinghub.infrastructure.adapter.rest.dto.BalanceResponse;
import com.bankinghub.infrastructure.adapter.rest.dto.PaymentRequest;
import com.bankinghub.infrastructure.adapter.rest.dto.PaymentResponse;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/transactions")
public class TransactionController {

    private static final Logger log = LoggerFactory.getLogger(TransactionController.class);

    private final ExecutePaymentUseCase executePaymentUseCase;
    private final GetBalanceUseCase getBalanceUseCase;
    private final ReconcileTransactionUseCase reconcileTransactionUseCase;
    private final TransactionRepository transactionRepository;

    public TransactionController(
            ExecutePaymentUseCase executePaymentUseCase,
            GetBalanceUseCase getBalanceUseCase,
            ReconcileTransactionUseCase reconcileTransactionUseCase,
            TransactionRepository transactionRepository) {
        this.executePaymentUseCase = executePaymentUseCase;
        this.getBalanceUseCase = getBalanceUseCase;
        this.reconcileTransactionUseCase = reconcileTransactionUseCase;
        this.transactionRepository = transactionRepository;
    }

    @PostMapping(value = "/pay", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public Mono<PaymentResponse> pay(@Valid @RequestBody PaymentRequest request) {
        log.info("REST: pay request received: accountId={}, bankCode={}, type={}, amount={}",
            request.accountId(), request.bankCode(), request.type(), request.amount());

        return executePaymentUseCase.execute(request.toCommand())
            .map(PaymentResponse::fromDomain)
            .doOnSuccess(r -> log.info("REST: payment completed: transactionId={}, status={}",
                r.transactionId(), r.status()));
    }

    @GetMapping(value = "/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
    public Mono<PaymentResponse> getById(@PathVariable UUID id) {
        log.info("REST: get transaction by id: {}", id);

        return transactionRepository.findById(id)
            .map(PaymentResponse::fromDomain)
            .switchIfEmpty(Mono.error(new IllegalArgumentException("Transaction not found: " + id)));
    }

    @GetMapping(value = "/account/{accountId}", produces = MediaType.APPLICATION_JSON_VALUE)
    public Flux<PaymentResponse> getByAccountId(@PathVariable String accountId) {
        log.info("REST: get transactions by accountId: {}", accountId);

        return transactionRepository.findByAccountId(accountId)
            .map(PaymentResponse::fromDomain);
    }

    @PostMapping("/reconcile")
    public Mono<PaymentResponse> reconcile(@RequestBody Map<String, UUID> request) {
        var transactionId = request.get("transactionId");
        if (transactionId == null) {
            return Mono.error(new IllegalArgumentException("transactionId is required"));
        }

        log.info("REST: reconcile transaction: {}", transactionId);

        return reconcileTransactionUseCase.reconcile(transactionId)
            .map(PaymentResponse::fromDomain);
    }

    @GetMapping(value = "/balance/{accountId}/{bankCode}", produces = MediaType.APPLICATION_JSON_VALUE)
    public Mono<BalanceResponse> getBalance(
            @PathVariable String accountId,
            @PathVariable String bankCode) {
        log.info("REST: get balance: accountId={}, bankCode={}", accountId, bankCode);

        return getBalanceUseCase.getBalance(accountId, bankCode)
            .map(money -> BalanceResponse.fromDomain(accountId, bankCode, money));
    }

    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    public Flux<PaymentResponse> getAll() {
        log.info("REST: get all transactions");

        return transactionRepository.findAll()
            .map(PaymentResponse::fromDomain);
    }
}
