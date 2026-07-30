# Unified Banking Hub

![Java 21](https://img.shields.io/badge/Java-21-orange?logo=openjdk)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.3.5-brightgreen?logo=spring)
![WebFlux](https://img.shields.io/badge/WebFlux-Reactive-brightgreen)
![RabbitMQ](https://img.shields.io/badge/RabbitMQ-3.13-red?logo=rabbitmq)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16-blue?logo=postgresql)
![Santander](https://img.shields.io/badge/Santander-EC0000?logo=santander)
![Itaú](https://img.shields.io/badge/Itaú-003399?logo=itau)
![Bradesco](https://img.shields.io/badge/Bradesco-CC092F?logo=bradesco)
![Banco do Brasil](https://img.shields.io/badge/Banco%20do%20Brasil-FFC72C?logo=banco-do-brasil)
![Resilience4j](https://img.shields.io/badge/Resilience4j-2.2.0-blueviolet)
![Micrometer](https://img.shields.io/badge/Micrometer-1.13-brightgreen)
![Prometheus](https://img.shields.io/badge/Prometheus-2.53-E6522C)
![OpenTelemetry](https://img.shields.io/badge/OpenTelemetry-1.37-4A154B?logo=opentelemetry)

**Hub de integração multi-banco para instituições financeiras brasileiras.** Executa pagamentos, consulta saldos e reconcilia transações com Santander, Itaú, Bradesco e Banco do Brasil usando WebFlux reativo, RabbitMQ para eventos e PostgreSQL para persistência.

---

## Sumário

- [Visão Geral](#visão-geral)
- [Arquitetura](#arquitetura)
- [Funcionalidades](#funcionalidades)
- [Stack Tecnológica](#stack-tecnológica)
- [Pré-requisitos](#pré-requisitos)
- [Início Rápido](#início-rápido)
- [Endpoints da API](#endpoints-da-api)
- [Bancos Suportados](#bancos-suportados)
- [Fluxo de Pagamento](#fluxo-de-pagamento)
- [Resilience4j](#resilience4j)
- [Estrutura do Projeto](#estrutura-do-projeto)
- [Testes](#testes)
- [Monitoramento](#monitoramento)
- [Variáveis de Ambiente](#variáveis-de-ambiente)
- [Contribuição](#contribuição)
- [Licença](#licença)

---

## Visão Geral

O Unified Banking Hub unifica a integração com os principais bancos brasileiros em uma única API. Cada operação de pagamento passa por **circuit breaker independente por banco**, é persistida de forma segura e dispara eventos via RabbitMQ para webhooks e sistemas downstream.

### Casos de Uso

- Plataformas de pagamento que operam com múltiplos bancos
- Sistemas de tesouraria e reconciliação financeira
- Apps de gestão financeira empresarial
- Marketplaces que precisam liquidar pagamentos em diferentes instituições
- Automação de contas a pagar e receber

---

## Arquitetura

```
┌──────────────────────────────────────────────────────────────────┐
│                       REST Controllers                           │
│              POST /api/transactions/pay                         │
│              GET  /api/transactions/{id}                        │
│              GET  /api/transactions/account/{accountId}         │
│              POST /api/transactions/reconcile                   │
└────────────────────────┬─────────────────────────────────────────┘
                         │
┌────────────────────────▼─────────────────────────────────────────┐
│                     Application Layer                            │
│  ┌──────────────────┐  ┌──────────────────┐  ┌────────────────┐ │
│  │ ExecutePayment   │  │  GetBalance      │  │ Reconcile      │ │
│  │ Service          │  │  Service         │  │ Service        │ │
│  └────────┬─────────┘  └────────┬─────────┘  └───────┬────────┘ │
└───────────┼──────────────────────┼──────────────────────┼────────┘
            │                      │                      │
┌───────────▼──────────────────────▼──────────────────────▼────────┐
│                       Domain Layer                                │
│  Transaction, BankAccount, Money, Bank (sealed), BankFactory     │
└──────────────────────────────────────────────────────────────────┘
            │                      │                      │
┌───────────▼──────────────────────▼──────────────────────▼────────┐
│                    Infrastructure Layer                           │
│  ┌────────────────┐  ┌──────────────┐  ┌──────────────────────┐  │
│  │ Bank Adapters  │  │  JPA/Persistence │  │  RabbitMQ/AMQP    │  │
│  │ (Santander,    │  │  (PostgreSQL) │  │  (Events, Webhooks) │  │
│  │  Itau, ...)    │  │              │  │                     │  │
│  └────────────────┘  └──────────────┘  └──────────────────────┘  │
└──────────────────────────────────────────────────────────────────┘
```

---

## Funcionalidades

- **Multi-banco** — Santander, Itaú, Bradesco, Banco do Brasil
- **WebFlux Reativo** — Alta performance com programação reativa
- **Circuit Breaker** — Resilience4j independente por banco
- **Event-Driven** — RabbitMQ para eventos de transação e webhooks
- **Reconciliação** — Mecanismo para conciliar transações com os bancos
- **Clean Architecture** — Domínio isolado, adptadores de banco plugáveis
- **BankFactory** — Padrão Factory para instanciar adapters por código do banco
- **Sealed Interface** — `Bank` como sealed interface garantindo type safety
- **Flyway** — Migrações versionadas do schema PostgreSQL

---

## Stack Tecnológica

| Tecnologia | Versão | Propósito |
|------------|--------|-----------|
| Java | 21 | Records, Pattern Matching, Virtual Threads |
| Spring Boot | 3.3.5 | WebFlux, JPA, AMQP, Validation, Actuator |
| Spring WebFlux | - | REST reativo (Netty) |
| RabbitMQ | 3.13 | Barramento de eventos e webhooks |
| PostgreSQL | 16 | Persistência transacional |
| Flyway | 10 | Migrações de banco |
| Resilience4j | 2.2.0 | Circuit Breaker, Retry, TimeLimiter |
| Testcontainers | 1.19.8 | Testes de integração |
| Docker | Compose V2 | Infraestrutura |
| Prometheus | 2.53 | Métricas e monitoramento |
| OpenTelemetry | 1.37 | Distributed tracing |
| Zipkin | 3.4 | Trace visualization |
| Jaeger | 1.60 | Trace visualization (OTLP) |

---

## Pré-requisitos

- **JDK 21** (com `--enable-preview`)
- **Docker & Docker Compose**
- **Maven 3.9+**

---

## Início Rápido

```bash
# 1. Clone
git clone https://github.com/amaralphp/unified_banking_hub.git
cd unified_banking_hub

# 2. Configure o ambiente
cp .env.example .env

# 3. Inicie a infraestrutura
docker compose up -d postgres rabbitmq

# 4. Build e execução
mvn clean spring-boot:run

# Acesse: http://localhost:8080

# Ou stack completo com Docker
docker compose up --build
```

---

## Endpoints da API

### POST /api/transactions/pay

Executar pagamento para um banco brasileiro.

```bash
curl -X POST http://localhost:8080/api/transactions/pay \
  -H "Content-Type: application/json" \
  -d '{
    "accountId": "ACC-12345",
    "bankCode": "SANTANDER",
    "amount": 1500.00,
    "currency": "BRL",
    "type": "PIX",
    "description": "Pagamento da fatura INV-2024-001",
    "targetAgency": "0001",
    "targetAccount": "12345-6"
  }'
```

### GET /api/transactions/{id}

Recuperar detalhes da transação por ID.

### GET /api/transactions/account/{accountId}

Listar todas as transações de uma conta.

### POST /api/transactions/reconcile

Disparar reconciliação com sistemas bancários.

---

## Bancos Suportados

| Banco | Código | ISPB | Adapter |
|-------|--------|------|---------|
| **Santander** | `SANTANDER` | 90400888 | `SantanderIntegrationAdapter` |
| **Itaú** | `ITAU` | 60701190 | `ItauIntegrationAdapter` |
| **Bradesco** | `BRADESCO` | 60746948 | `BradescoIntegrationAdapter` |
| **Banco do Brasil** | `BANCO_DO_BRASIL` | 00000000 | `BancoDoBrasilIntegrationAdapter` |

---

## Fluxo de Pagamento

```
Cliente
  │
  ▼
PaymentRequest → Controller
  │
  ▼
ExecutePaymentUseCase
  │
  ├── BankFactory.getBank("SANTANDER")
  │
  ├── CircuitBreaker (SANTANDER)
  │     ├── CLOSED? → prossegue
  │     └── OPEN? → falha rápida
  │
  ├── BankIntegrationPort.sendPayment()
  │     └── HTTP request via WebClient
  │
  ├── TransactionRepository.save()
  │
  └── WebhookPublisher.publish(event)
        │
        ▼
    RabbitMQ → TransactionEventConsumer
        │
        ▼
    WebhookEvent (para callback do cliente)
```

---

## Resilience4j

Configuração por banco:

| Parâmetro | Valor |
|-----------|-------|
| Failure Rate Threshold | 50% |
| Sliding Window | 10 chamadas |
| Wait Duration (OPEN) | 30s |
| Timeout | 5s por chamada |
| Retry | 3 tentativas |
| Backoff | Exponencial |

---

## Estrutura do Projeto

```
src/main/java/com/bankinghub/
├── domain/
│   ├── entity/
│   │   ├── Transaction.java         # Transação financeira
│   │   ├── BankAccount.java         # Conta bancária
│   │   ├── Money.java               # Value Object monetário
│   │   ├── Bank.java                # Sealed interface (Santander, Itau, etc.)
│   │   ├── TransactionStatus.java   # Status da transação
│   │   ├── TransactionType.java     # Tipo (PIX, TED, etc.)
│   │   ├── AccountStatus.java       # Status da conta
│   │   └── AccountType.java         # Tipo de conta
│   └── service/
│       └── BankFactory.java         # Factory pattern para bancos
├── application/
│   ├── port/
│   │   ├── input/                   # Use cases
│   │   └── output/                  # Repositories, BankIntegration, Webhook
│   ├── event/                       # Eventos de domínio
│   └── usecase/
│       ├── ExecutePaymentService.java
│       ├── GetBalanceService.java
│       └── ReconcileTransactionService.java
└── infrastructure/
    ├── adapter/
    │   ├── bank/                    # Adaptadores por banco
    │   ├── amqp/                    # RabbitMQ (config, consumer, publisher)
    │   ├── persistence/             # JPA entities + adapters
    │   └── rest/                    # Controller, DTOs, ExceptionHandler
    └── config/
        ├── WebClientConfig.java
        └── Resilience4jConfig.java
```

---

## Testes

```bash
# Todos os testes
mvn test

# Com cobertura e integração
mvn verify
```

---

## Monitoramento

| Endpoint | Descrição |
|----------|-----------|
| `GET /actuator/health` | Health check (PostgreSQL, RabbitMQ) |
| `GET /actuator/circuitbreakers` | Estados dos circuit breakers |
| `GET /actuator/retries` | Configurações de retry |
| `GET /actuator/metrics` | Métricas Micrometer |
| `GET /actuator/prometheus` | Métricas no formato Prometheus |
| `GET /actuator/info` | Informações da aplicação |

### Tracing Distribuído

Tracing via OpenTelemetry com exportação para Zipkin e Jaeger.

---

## Variáveis de Ambiente

| Variável | Default | Descrição |
|----------|---------|-----------|
| `SPRING_RABBITMQ_HOST` | `localhost` | Host RabbitMQ |
| `SPRING_RABBITMQ_PORT` | `5672` | Porta RabbitMQ |
| `SPRING_DATASOURCE_URL` | `jdbc:postgresql://localhost:5432/bankinghub` | URL JDBC |
| `SPRING_DATASOURCE_USERNAME` | `bankinghub` | Usuário |
| `SPRING_DATASOURCE_PASSWORD` | `bankinghub123` | Senha |
| `SERVER_PORT` | `8080` | Porta HTTP |

---

## Contribuição

1. Fork o projeto
2. Crie sua branch (`git checkout -b feature/nova-funcionalidade`)
3. Commit suas mudanças (`git commit -m 'Adiciona nova funcionalidade'`)
4. Push para a branch (`git push origin feature/nova-funcionalidade`)
5. Abra um Pull Request

---

## Licença

Proprietário — Todos os direitos reservados.
