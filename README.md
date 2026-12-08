 # Payment Gateway POC

A real-world style **Payment Gateway** backend built with **Java 21** and **Spring Boot 4**, modelled on how gateways such as Razorpay and Stripe work.

It covers the core problems every payment system must solve: a strict payment state machine, safe retries with idempotency keys, bank timeouts, optimistic locking, and never storing card data.

---

## Architecture

```
 Merchant ──► Payment Service (8080) ──► Mock Bank Simulator (8081)
 (Postman)        │                         approve / decline / slow / timeout
                  ▼
             PostgreSQL (Docker, 5433)
```

| Service | Responsibility |
|---|---|
| **payment-service** | Orders, payments, capture, state machine, idempotency, audit trail |
| **mock-bank-simulator** | Simulates acquirer + card network + issuer. Card number decides the behaviour. |

---

## Tech Stack

Java 21 · Spring Boot 4.2 · Spring Data JPA (Hibernate 7) · PostgreSQL 16 · Flyway · Docker Compose · JUnit 5 · Lombok

---

## Key Design Decisions

| Problem | Solution |
|---|---|
| Invalid status changes (e.g. FAILED → CAPTURED) | Central `PaymentStateMachine`; every change goes through one service and is recorded in `payment_status_history` |
| Duplicate requests on network retry | `Idempotency-Key` header: claim via DB unique constraint, store response, replay on retry |
| Bank timeout — did the bank debit or not? | Payment stays **PENDING** (never assumed FAILED); resolved later via bank status enquiry |
| Long bank calls holding DB connections | No DB transaction is open during the bank call (two short transactions instead) |
| Concurrent updates to the same payment | Optimistic locking with `@Version` → `409 CONCURRENT_UPDATE` |
| Money precision | Amounts stored as `BIGINT` in the smallest unit (paise), never `double` |
| Card data security | Card number and CVV are never stored or logged — only last 4 digits and network |
| Amount tampering | Payment amount is always taken from the order, not the payment request |

---

## Payment Lifecycle

```
CREATED ──► PENDING ──► AUTHORIZED ──► CAPTURED ──► REFUNDED / PARTIALLY_REFUNDED
               │             │
               ▼             ▼
            FAILED        VOIDED
```

---

## How to Run

**Prerequisites:** Java 21, Docker Desktop

```bash
# 1. Start PostgreSQL
docker compose up -d

# 2. Start the mock bank (port 8081)
cd mock-bank-simulator
./mvnw spring-boot:run

# 3. Start the payment service (port 8080) — in a new terminal
cd payment-service
./mvnw spring-boot:run
```

Flyway creates the tables and a test merchant (`merch_test_001`) on first start.

---

## API Overview

All requests need the header `X-Merchant-Id: merch_test_001`.
`POST` requests optionally accept `Idempotency-Key: <unique-value>`.

| Method | Endpoint | Description |
|---|---|---|
| POST | `/v1/orders` | Create an order |
| GET | `/v1/orders/{id}` | Get an order |
| POST | `/v1/payments` | Pay for an order with a card |
| GET | `/v1/payments/{id}` | Get a payment |
| POST | `/v1/payments/{id}/capture` | Capture an authorized payment |

### Example

```bash
curl -X POST http://localhost:8080/v1/orders \
  -H "Content-Type: application/json" \
  -H "X-Merchant-Id: merch_test_001" \
  -H "Idempotency-Key: order-key-001" \
  -d '{"amount": 50000, "currency": "INR", "receipt": "rcpt_001"}'
```

---

## Test Cards (Mock Bank)

| Card number | Behaviour |
|---|---|
| `4111111111111111` | Approved |
| `4000000000000002` | Declined — insufficient funds |
| `4000000000000069` | Declined — expired card |
| `4000000000003220` | Approved after 10 s (slow bank) |
| `4000000000000119` | Bank replies after 30 s → gateway timeout → payment stays PENDING |

---

## Roadmap

- [x] **Phase 1** — Orders, payments, capture, state machine, mock bank, idempotency
- [ ] **Phase 2** — Pending-payment resolver job, retries, void, refunds
- [ ] **Phase 3** — Transactional outbox, Kafka, signed webhooks with retries
- [ ] **Phase 4** — API key auth, tokenization, rate limiting, log masking
- [ ] **Phase 5** — Daily reconciliation against bank settlement file