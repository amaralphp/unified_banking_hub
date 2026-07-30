package com.bankinghub.infrastructure.adapter.rest.dto;

import com.bankinghub.domain.entity.Money;

import java.math.BigDecimal;

public record BalanceResponse(
    String accountId,
    String bankCode,
    BigDecimal amount,
    String currency
) {
    public static BalanceResponse fromDomain(String accountId, String bankCode, Money money) {
        return new BalanceResponse(accountId, bankCode, money.amount(), money.currency());
    }
}
