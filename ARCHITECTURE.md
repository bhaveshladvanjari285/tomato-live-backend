# System Architecture — Tomato Live Backend

## 1. High-Level Overview
Tomato Live is a real-time food delivery and order dispatch backend built with *Java 17+* and *Spring Boot*. It handles multi-role authentication, order lifecycle management, geospatial rider dispatch, real-time location streaming, and secure payment webhooks.

---

## 2. Technology Stack & Infrastructure
* *Backend Framework:* Spring Boot (REST APIs, Spring Security, Spring Data JPA)
* *Primary Database:* MySQL 8+ (ACID transactions, relational entity storage)
* *In-Memory Store & Geo Engine:* Redis (Geospatial indexing, idempotency key caching)
* *Real-Time Communication:* Server-Sent Events (SSE) & WebSockets (STOMP)
* *API Documentation:* OpenAPI 3 / Swagger UI

---

## 3. Core Data Model & Concurrency
* *Users & Roles:* Role-based access control (CUSTOMER, RIDER, ADMIN) secured via stateless *JWT authentication*.
* *Orders & State Machine:* Strict legal order status transitions (CREATED → ACCEPTED → PREPARING → PICKED_UP → DELIVERED / CANCELLED).
* *Optimistic Locking (@Version):* Implemented on order entities to prevent race conditions when multiple riders or systems attempt simultaneous updates.
* *Idempotency Keys:* Backed by Redis (Idempotency-Key header) to safely handle duplicate order creation or retry requests without duplicate database writes.

---

## 4. Key Architectural Flows & Trade-offs

### A. Geospatial Rider Dispatch (Redis GEO)
* *How it works:* Rider coordinates are ingested via POST /api/dispatch/riders/{riderId}/location and stored using Redis GEOADD. Nearest available riders are queried in sub-millisecond time using GEORADIUS.
* *Trade-off:* Using Redis GEO instead of MySQL spatial queries drastically reduces latency for high-frequency GPS updates, trading off slight eventual consistency for real-time speed.

### B. Live Order Tracking (SSE & WebSockets)
* *How it works:* Clients subscribe to live updates via GET /api/orders/{id}/track (SSE) or /topic/orders/{orderId} (WebSockets) as riders push coordinates to POST /api/tracking/orders/{orderId}/location.
* *Trade-off:* Dual support ensures lightweight HTTP streaming compatibility (SSE) alongside bidirectional socket communication where required.

### C. Secure Webhooks & AI Support
* *Payment Verification:* POST /api/payments/webhook validates incoming payloads using *HMAC-SHA256* signatures before updating order payment status.
* *Grounded AI Support:* POST /api/support/ask fetches live order state from MySQL to ground AI responses in real-time order context rather than static FAQs.

---

## 5. Future Improvements (Production Readiness)
* *Event-Driven Messaging:* Introduce Apache Kafka or RabbitMQ to decouple location ingestion from database persistence under extreme load.
* *Horizontal Scaling:* Use Redis Pub/Sub to synchronize WebSocket/SSE sessions across multiple stateless Spring Boot instances.
* *Rate Limiting:* Add distributed Redis rate limiting on public authentication and webhook endpoints.
