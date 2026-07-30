# Unified Banking Hub

![Java 21](https://img.shields.io/badge/Java-21%20(Preview)-orange?logo=openjdk)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.3.5-brightgreen?logo=spring)
![WebFlux](https://img.shields.io/badge/WebFlux-Reactive-brightgreen)
![RabbitMQ](https://img.shields.io/badge/RabbitMQ-3.13-red?logo=rabbitmq)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16-blue?logo=postgresql)
![Santander](https://img.shields.io/badge/Santander-EC0000?logo=santander)
![Itaú](https://img.shields.io/badge/Itaú-003399?logo=itau)
![Bradesco](https://img.shields.io/badge/Bradesco-CC092F?logo=bradesco)
![Banco do Brasil](https://img.shields.io/badge/Banco%20do%20Brasil-FFC72C?logo=banco-do-brasil)
![Resilience4j](https://img.shields.io/badge/Resilience4j-2.2.0-blueviolet)

Multi-bank integration hub for Brazilian banking built with **Clean Architecture**, **WebFlux**, **RabbitMQ**, and **PostgreSQL**. Supports Santander, Itaú, Bradesco, and Banco do Brasil.

## Architecture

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

## Flow

```
Client → PaymentRequest → Controller → ExecutePaymentUseCase
                                          ↓
                              BankFactory.getBank(code)
                                          ↓
                              CircuitBreaker (per bank)
                                          ↓
                              BankIntegrationPort.sendPayment()
                                          ↓
                              TransactionRepository.save()
                                          ↓
                              WebhookPublisher.publish(event)
                                          ↓
                              RabbitMQ → TransactionEventConsumer
                                          ↓
                              WebhookEvent (to client callback)
```

## API Endpoints

### POST /api/transactions/pay
Execute a payment to a Brazilian bank.

```json
{
  "accountId": "ACC-12345",
  "bankCode": "SANTANDER",
  "amount": 1500.00,
  "currency": "BRL",
  "type": "PIX",
  "description": "Payment for invoice INV-2024-001",
  "targetAgency": "0001",
  "targetAccount": "12345-6"
}
```

### GET /api/transactions/{id}
Retrieve transaction details by ID.

### GET /api/transactions/account/{accountId}
List all transactions for an account.

### POST /api/transactions/reconcile
Trigger reconciliation with bank systems.

## Banks Supported

| Bank | Code | ISPB | Adapter |
|------|------|------|---------|
| Santander | SANTANDER | 90400888 | SantanderIntegrationAdapter |
| Itaú | ITAU | 60701190 | ItauIntegrationAdapter |
| Bradesco | BRADESCO | 60746948 | BradescoIntegrationAdapter |
| Banco do Brasil | BANCO_DO_BRASIL | 00000000 | BancoDoBrasilIntegrationAdapter |

## Prerequisites

- Java 21 (with --enable-preview)
- Docker & Docker Compose
- Maven 3.9+

## Quick Start

```bash
# Clone
git clone <repo> && cd unified-banking-hub

# Copy environment
cp .env.example .env

# Start infrastructure
docker compose up -d postgres rabbitmq

# Build and run
mvn clean spring-boot:run

# Or run all with Docker
docker compose up --build
```

## Resilience4j Configuration

Per-bank circuit breakers with:
- 50% failure rate threshold
- 10 calls in sliding window
- 30s wait duration in open state
- Timeout: 5s per bank call
- Retry: 3 attempts with exponential backoff

## Testing

```bash
mvn clean verify
```

## License

Proprietary - All rights reserved.
