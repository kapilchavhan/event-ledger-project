# Event Ledger Take-Home Project

Two Spring Boot microservices process financial transaction events with idempotency, out-of-order tolerance, local persistence, trace propagation, structured logging, metrics, and resiliency.

## Architecture

```text
Browser / Client -> Event Gateway API :8080 -> Account Service :8081
```

### Event Gateway API
Public-facing service. It validates transaction events, enforces idempotency using `eventId`, stores every accepted event in its own H2 database, and calls Account Service through REST.

Endpoints:

| Method | Endpoint | Description |
|---|---|---|
| POST | `/events` | Submit transaction event |
| GET | `/events/{id}` | Retrieve event by eventId |
| GET | `/events?account={accountId}` | List events ordered by `eventTimestamp` |
| GET | `/accounts/{id}/balance` | Gateway proxy for balance lookup |
| GET | `/health` | Gateway health |

### Account Service
Internal service. It owns account ledger state in a separate H2 database. It computes balances as `sum(CREDIT) - sum(DEBIT)`.

Endpoints:

| Method | Endpoint | Description |
|---|---|---|
| POST | `/accounts/{accountId}/transactions` | Apply transaction idempotently |
| GET | `/accounts/{accountId}/balance` | Current balance |
| GET | `/accounts/{accountId}` | Account details and recent transactions |
| GET | `/health` | Account service health |

## Key Design Decisions

### Idempotency
Both services use `eventId` as the primary key. If the same event is submitted again, the Gateway returns the original event with HTTP `200 OK` and does not call Account Service again. Account Service is also defensive and ignores duplicate transaction event IDs.

### Out-of-order events
Events are stored with their original `eventTimestamp`. Gateway event listing sorts by `eventTimestamp ASC`. Account balance is computed from all transaction rows, so arrival order does not affect correctness.

### Resiliency pattern
Gateway uses Resilience4j `CircuitBreaker` + `Retry` + a 2-second timeout for calls to Account Service.

Reason: this protects the public API from slow or failing downstream behavior. After repeated failures, the circuit opens and Gateway quickly returns `503 Service Unavailable` instead of hanging or exhausting request threads.

### Graceful degradation
When Account Service is down:

- `POST /events` returns `503 Service Unavailable` with a clear message.
- `GET /events/{id}` still works from the Gateway database.
- `GET /events?account=...` still works from the Gateway database.
- Balance lookups return `503 Service Unavailable`.

Current behavior intentionally stores the event before downstream apply, so local event retrieval works even if downstream apply fails. A production enhancement would add `PENDING_APPLY` status and async replay.

### Trace propagation
Gateway creates or accepts `X-Trace-Id`. The same header is propagated to Account Service. Both services put `traceId` in MDC and JSON logs.

### Observability
- JSON structured logs through `logstash-logback-encoder`.
- Health endpoints at `/health` and actuator `/actuator/health`.
- Custom Micrometer counters:
  - `gateway.events.submitted`
  - `gateway.events.get`
  - `gateway.events.list`
  - `account.transactions.applied`
- Prometheus metrics exposed at `/actuator/prometheus`.

## Prerequisites

- Java 17+
- Maven 3.9+
- Docker Desktop, optional but preferred

## Run locally with Maven

Terminal 1:

```bash
cd account-service
mvn spring-boot:run
```

Terminal 2:

```bash
cd event-gateway
ACCOUNT_SERVICE_URL=http://localhost:8081 mvn spring-boot:run
```

Gateway: `http://localhost:8080`
Account Service: `http://localhost:8081`

## Run with Docker Compose

From repository root:

```bash
docker compose up --build
```

## Run tests

From repository root:

```bash
mvn test
```

Tests cover:

- Idempotency
- Out-of-order event listing
- Balance calculation
- Validation errors
- Account Service failure handling
- Trace propagation
- Gateway to Account Service integration using WireMock

## Sample request

```bash
curl -i -X POST http://localhost:8080/events \
  -H 'Content-Type: application/json' \
  -H 'X-Trace-Id: demo-trace-001' \
  -d '{
    "eventId": "evt-001",
    "accountId": "acct-123",
    "type": "CREDIT",
    "amount": 150.00,
    "currency": "USD",
    "eventTimestamp": "2026-05-15T14:02:11Z",
    "metadata": {"source":"mainframe-batch","batchId":"B-9042"}
  }'
```

Duplicate submission returns `200 OK`; first submission returns `201 Created`.

## Suggested commit history

1. Initialize multi-module Spring Boot project
2. Add Account Service ledger APIs and tests
3. Add Gateway event APIs, validation, and idempotency
4. Add trace propagation and structured JSON logging
5. Add Resilience4j circuit breaker/retry/timeout
6. Add Docker Compose and README
