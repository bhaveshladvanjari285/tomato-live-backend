# Tomato Live — Backend Engineering Challenge

Java 17 + Spring Boot backend foundation for the Round 2 assignment.

## Current implementation status

This repository is the **Phase 1 foundation**, not yet a final challenge submission.

- [x] Spring Boot / Maven project structure
- [x] MySQL and Redis local services via Docker Compose
- [x] Shared API error response and request validation
- [x] Initial order persistence and required `Idempotency-Key` header
- [x] Health endpoint and starter test
- [ ] JWT authentication and role authorization
- [ ] Legal order state transitions and durable idempotency
- [ ] Rider location ingestion and Redis GEO nearest-rider lookup
- [ ] Queue-driven asynchronous dispatch with concurrency safety and offer timeout
- [ ] SSE/WebSocket tracking and ETA updates
- [ ] HMAC payment webhook verification and replay protection
- [ ] AI support tool-calling grounded in order data
- [ ] Exact evaluation hooks, simulator, integration tests, deployment docs

## Requirements

- JDK 17+
- Maven 3.9+
- Docker Desktop (recommended)

## Run dependencies

```bash
docker compose up -d
```

MySQL: `localhost:3306`, database `tomato_live`, user `tomato`, password `tomato_dev_password`.
Redis: `localhost:6379`.

These are local development credentials only. Change them before deployment.

## Run the API

```bash
mvn spring-boot:run
```

Health check: `GET http://localhost:8080/api/health`

Swagger UI: `http://localhost:8080/docs`

## Current order API

Create:
```bash
curl -X POST http://localhost:8080/api/orders \
  -H "Content-Type: application/json" \
  -H "Idempotency-Key: demo-order-001" \
  -d '{"customerId":"customer-1","restaurantId":"restaurant-1","total":249.50}'
```

Fetch:
```bash
curl http://localhost:8080/api/orders/ORDER_ID
```

## Run tests

```bash
mvn test
```

## Important challenge contract

The screenshots specify additional exact evaluation routes including `POST /api/eval/actors`,
`GET /api/riders/{id}/offers`, `POST /api/payments/webhook`, and order tracking via
`GET /api/orders/{id}/track` (SSE) or a WebSocket channel. These are not implemented in Phase 1.
They must be implemented and verified before submission. Keep the exact route names and payload
shapes from the problem statement.

## Suggested implementation sequence

1. Foundation and local environment
2. Authentication, users, roles, validation
3. Order state machine + idempotency
4. Rider GPS + Redis GEO
5. Queue-based dispatch + race-condition protection
6. Real-time tracking + ETA
7. Payment webhook security
8. AI support + delay classification
9. Evaluation hooks, simulator, tests, OpenAPI, deployment
