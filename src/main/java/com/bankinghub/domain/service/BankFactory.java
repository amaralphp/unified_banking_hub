package com.bankinghub.domain.service;

import com.bankinghub.domain.entity.Bank;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public final class BankFactory {

    private static final Map<String, Bank> BANK_REGISTRY = new ConcurrentHashMap<>();

    static {
        register(new Bank.Santander());
        register(new Bank.Itau());
        register(new Bank.Bradesco());
        register(new Bank.BancoDoBrasil());
    }

    private BankFactory() {}

    public static void register(Bank bank) {
        BANK_REGISTRY.put(bank.code().toUpperCase(), bank);
    }

    public static Bank getBank(String code) {
        var bank = BANK_REGISTRY.get(code.toUpperCase());
        if (bank == null) {
            throw new IllegalArgumentException("Unsupported bank code: " + code
                + ". Supported: " + BANK_REGISTRY.keySet());
        }
        return bank;
    }

    public static Optional<Bank> findBank(String code) {
        return Optional.ofNullable(BANK_REGISTRY.get(code.toUpperCase()));
    }

    public static Bank detectBankByIspb(String ispb) {
        return BANK_REGISTRY.values().stream()
            .filter(b -> b.ispb().equals(ispb))
            .findFirst()
            .orElseThrow(() -> new IllegalArgumentException("No bank found for ISPB: " + ispb));
    }

    public static Bank detectBankByAccountNumber(String accountNumber) {
        if (accountNumber == null || accountNumber.isBlank()) {
            throw new IllegalArgumentException("Account number must not be blank");
        }
        var upper = accountNumber.toUpperCase();
        if (upper.startsWith("001")) return new Bank.BancoDoBrasil();
        if (upper.startsWith("033") || upper.startsWith("237")) return new Bank.Santander();
        if (upper.startsWith("341")) return new Bank.Itau();
        if (upper.startsWith("745") || upper.startsWith("237")) return new Bank.Bradesco();
        throw new IllegalArgumentException("Could not detect bank from account: " + accountNumber);
    }

    public static boolean isSupported(String code) {
        return BANK_REGISTRY.containsKey(code.toUpperCase());
    }

    public static int bankCount() {
        return BANK_REGISTRY.size();
    }
}
