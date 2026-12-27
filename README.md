# Tomato Live — Backend Engineering Challenge

Java 17 + Spring Boot backend implementation for the Round 2 assignment.

## Current implementation status

All core backend modules and evaluation routes are implemented and verified:

- [x] Spring Boot / Maven project structure
- [x] MySQL and Redis local services via Docker Compose / local instances
- [x] Shared API error response and request validation
- [x] Initial order persistence and Redis-backed Idempotency-Key header
- [x] Health endpoint and automated JUnit 5 tests
- [x] JWT authentication and role authorization (CUSTOMER, RESTAURANT, RIDER, ADMIN)
- [x] Legal order state transitions and optimistic locking (@Version) concurrency safety
- [x] Rider location ingestion and Redis GEO nearest-rider lookup (GEOADD / GEORADIUS)
- [x] Real-time tracking via SSE (GET /api/orders/{id}/track) and WebSocket (/ws -> /topic/orders/{orderId})
- [x] HMAC-SHA256 payment webhook verification (POST /api/payments/webhook)
- [x] AI support endpoint grounded in live order data (POST /api/support/ask)
- [x] Evaluation hooks (POST /api/eval/actors, GET /api/riders/{id}/offers), OpenAPI docs, and tests

## Requirements

- JDK 17+
- Maven 3.9+
- MySQL 8+ & Redis

## Run dependencies

bash
docker compose up -d


MySQL: localhost:3306, database tomato_live, user tomato, password tomato_dev_password.
Redis: localhost:6379.

## Run the API

bash
mvn spring-boot:run


Health check: GET http://localhost:8080/api/health
Swagger UI: http://localhost:8080/docs

## Run tests

bash
mvn test


## Key API Endpoints

- *Auth & Eval:* POST /api/auth/register, POST /api/auth/login, POST /api/eval/actors
- *Orders:* POST /api/orders, GET /api/orders/{id}, GET /api/orders, PATCH /api/orders/{id}/status
- *Dispatch:* POST /api/dispatch/riders/{riderId}/location, POST /api/dispatch/orders/{orderId}/auto-assign, GET /api/riders/{id}/offers
- *Tracking:* GET /api/orders/{id}/track (SSE), POST /api/tracking/orders/{orderId}/location, WebSocket /ws
- *Payments & Support:* POST /api/payments/webhook, POST /api/support/ask