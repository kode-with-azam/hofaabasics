# Idempotency key on the payment API

From the build guide: Phase 6. Events: Kafka, outbox, idempotency key, competing consumers, dead letter queue → Step 6.6 Idempotency key on the HTTP API.

```mermaid
sequenceDiagram
  autonumber
  actor U as Shopper
  participant A as Angular app
  participant O as order-service
  participant DB as orders DB
  U->>A: Double-click Place order
  A->>O: POST /api/orders, Idempotency-Key k1
  A->>O: POST /api/orders, Idempotency-Key k1
  O->>DB: INSERT key k1 (first request inserts the row)
  O->>DB: INSERT key k1 (second request: 0 rows, key exists, no response yet)
  O-->>A: 409 request in progress (second request)
  O->>DB: Create the order and store the response on key k1 (same transaction)
  O-->>A: 201 order 8f3c (first request)
  A->>O: Retry with k1 later
  O-->>A: 201 order 8f3c from the stored response, no new order
```
