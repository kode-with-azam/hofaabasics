# The shop's support inbox

From the build guide: Phase S4. Complaints, support and account suspension → Step S4.3 The shop's support inbox.

```mermaid
sequenceDiagram
  autonumber
  actor C as Customer
  participant SP as order-service (support)
  participant OQ as order-service (orderquery)
  participant K as Kafka support.events
  participant N as notification-service
  actor A as Support agent
  participant P as payment-service
  C->>SP: POST /api/support/complaints (order 8f3c, NOT_RECEIVED, photo)
  SP->>OQ: OrderViews.findForCustomer(8f3c, customer), in process (owner check)
  SP->>SP: save ticket C-1042, deadlines; outbox ComplaintOpened
  SP-->>C: 201 C-1042
  K->>N: ComplaintOpened
  N->>A: "New complaint C-1042"
  A->>SP: reply, then resolution REFUND
  SP->>P: POST /internal/payments/{id}/refunds (Idempotency-Key = ticket ID)
  SP->>K: ComplaintResolved
  K->>N: ComplaintResolved
  N->>C: "Your complaint was resolved: refund issued"
```
