# Accept, queue, process (load leveling)

From the build guide: Phase 9. CQRS read model and load leveling → Step 9.5 Accept, queue, process.

```mermaid
sequenceDiagram
  autonumber
  actor U as Shopper
  participant API as order-service (accept)
  participant R as Redis
  participant K as Kafka checkout.requests
  participant W as order-service-worker
  participant DB as orders DB
  U->>API: POST /api/flash-sale/42/orders with Idempotency-Key
  API->>R: DECR sale:42:remaining
  alt below zero
    API->>R: INCR sale:42:remaining
    API-->>U: 409 sold out
  else stock left
    API->>K: CheckoutRequested, key = customerId
    API-->>U: 202 Accepted, Location /api/checkout-requests/r1
  end
  loop at the rate Postgres can take (75 per second per pod)
    W->>K: poll
    W->>DB: Place the order (normal saga)
  end
  U->>API: GET /api/checkout-requests/r1 every second
  API-->>U: PENDING, then the order ID or a failure
```
