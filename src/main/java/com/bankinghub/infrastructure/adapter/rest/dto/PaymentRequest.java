package com.bankinghub.infrastructure.adapter.rest.dto;

import com.bankinghub.domain.entity.Money;
import com.bankinghub.domain.entity.TransactionType;
import com.bankinghub.application.port.input.ExecutePaymentUseCase.PaymentCommand;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public record PaymentRequest(
    @NotBlank(message = "accountId is required")
    String accountId,

    @NotBlank(message = "bankCode is required")
    String bankCode,

    @NotNull(message = "amount is required")
    @DecimalMin(value = "0.01", message = "amount must be greater than zero")
    @Positive
    BigDecimal amount,

    String currency,

    @NotNull(message = "type is required")
    TransactionType type,

    String description,

    String targetAgency,

    String targetAccount,

    String targetDigit
) {
    public PaymentCommand toCommand() {
        var moneyCurrency = currency != null && !currency.isBlank() ? currency : Money.BRL;
        return new PaymentCommand(
            accountId,
            bankCode,
            Money.of(amount, moneyCurrency),
            type,
            description != null ? description : "",
            targetAgency != null ? targetAgency : "",
            targetAccount != null ? targetAccount : "",
            targetDigit != null ? targetDigit : ""
        );
    }
}
