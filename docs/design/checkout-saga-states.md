# Checkout saga states

From the build guide: Phase 8. Checkout saga → Step 8.3 Saga state table.

```mermaid
stateDiagram-v2
  [*] --> STARTED: order PENDING saved, ReserveStock sent
  STARTED --> STOCK_RESERVED: StockReserved
  STARTED --> CANCELLED: StockReservationFailed
  STOCK_RESERVED --> PAID: PaymentSucceeded
  STOCK_RESERVED --> COMPENSATING: PaymentFailed or deadline passed
  COMPENSATING --> CANCELLED: StockReleased
  PAID --> COMPLETED: order CONFIRMED
  COMPLETED --> [*]
  CANCELLED --> [*]
```
