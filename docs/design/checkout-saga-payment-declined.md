# Checkout saga: payment declined, with compensation

From the build guide: Phase 8. Checkout saga → Step 8.2 Steps and compensations.

```mermaid
sequenceDiagram
  autonumber
  participant O as order-service (orchestrator)
  participant I as inventory-service
  participant P as payment-service
  O->>I: ReserveStock
  I-->>O: StockReserved
  O->>P: ChargePayment
  P-->>O: PaymentFailed (card declined)
  O->>O: Saga COMPENSATING
  O->>I: ReleaseStock
  I-->>O: StockReleased
  O->>O: Saga CANCELLED, order CANCELLED, outbox OrderCancelled
  Note over O,P: If a reply never comes, the deadline job (Step 8.6) asks the provider by idempotency key before compensating
```
