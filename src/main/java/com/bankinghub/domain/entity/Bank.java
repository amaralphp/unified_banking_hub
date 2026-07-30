package com.bankinghub.domain.entity;

public sealed interface Bank {

    String code();
    String name();
    String ispb();

    default String circuitBreakerName() {
        return code().toLowerCase() + "-bank";
    }

    record Santander() implements Bank {
        @Override
        public String code() { return "SANTANDER"; }
        @Override
        public String name() { return "Santander"; }
        @Override
        public String ispb() { return "90400888"; }
    }

    record Itau() implements Bank {
        @Override
        public String code() { return "ITAU"; }
        @Override
        public String name() { return "Itaú Unibanco"; }
        @Override
        public String ispb() { return "60701190"; }
    }

    record Bradesco() implements Bank {
        @Override
        public String code() { return "BRADESCO"; }
        @Override
        public String name() { return "Bradesco"; }
        @Override
        public String ispb() { return "60746948"; }
    }

    record BancoDoBrasil() implements Bank {
        @Override
        public String code() { return "BANCO_DO_BRASIL"; }
        @Override
        public String name() { return "Banco do Brasil"; }
        @Override
        public String ispb() { return "00000000"; }
    }
}
