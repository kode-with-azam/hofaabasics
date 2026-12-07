# Checkout saga: happy path

From the build guide: Phase 8. Checkout saga → Step 8.2 Steps and compensations.

```mermaid
sequenceDiagram
  autonumber
  participant O as order-service (orchestrator)
  participant K as Kafka
  participant I as inventory-service
  participant P as payment-service
  O->>O: Save order PENDING, saga STARTED, outbox ReserveStock (one transaction)
  O->>K: ReserveStock (inventory.commands)
  K->>I: ReserveStock
  I->>I: UPDATE stock WHERE available >= qty, outbox StockReserved
  I->>K: StockReserved (inventory.events)
  K->>O: StockReserved
  O->>O: Saga STOCK_RESERVED, outbox ChargePayment
  O->>K: ChargePayment (payment.commands)
  K->>P: ChargePayment
  P->>P: Charge the provider (Phase 7), outbox PaymentSucceeded
  P->>K: PaymentSucceeded (payment.events)
  K->>O: PaymentSucceeded
  O->>O: Saga PAID then COMPLETED, order CONFIRMED, outbox OrderConfirmed
```
