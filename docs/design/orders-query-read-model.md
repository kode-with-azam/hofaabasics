# Orders query from the read model

From the build guide: Phase 9. CQRS read model and load leveling → Step 9.3 Query endpoint.

```mermaid
sequenceDiagram
  autonumber
  actor U as Shopper
  participant G as Gateway
  participant OS as order-service (ordering)
  participant K as Kafka
  participant Q as order-service (orderquery)
  participant M as MongoDB orderview
  U->>G: POST /api/orders
  G->>OS: Route to order-service
  OS-->>U: 201, order 8f3c PENDING
  OS->>K: OrderPlaced (through the outbox)
  K->>Q: OrderPlaced
  Q->>M: Upsert order_view if the event version is newer
  U->>G: GET /api/orders/8f3c
  G->>Q: Same service, the orderquery controller answers
  Q->>M: Find 8f3c
  alt already projected
    M-->>Q: document
  else not there yet
    Q->>OS: OrderQueries.findById(8f3c), a method call in the same process
    OS-->>Q: order
  end
  Q-->>U: 200 order 8f3c
```
