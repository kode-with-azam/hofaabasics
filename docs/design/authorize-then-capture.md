# Authorize now, capture on fulfilment

From the build guide: Phase 8. Checkout saga → Step 8.9 Authorize now, capture on fulfilment.

```mermaid
sequenceDiagram
  autonumber
  participant O as order-service
  participant P as payment-service
  participant PSP as Card provider
  participant S as shipping-service
  actor A as Shop admin
  O->>P: AuthorizePayment (key 8f3c:authorize)
  P->>PSP: authorize, capture later
  PSP-->>P: authorized, expires in 7 days
  P-->>O: PaymentAuthorized
  O->>O: order CONFIRMED (payment held)
  A->>O: Fulfil 2 of 3 lines
  O->>P: CapturePayment (2 lines, key 8f3c:capture)
  P->>PSP: capture partial amount
  PSP-->>P: captured, the rest of the hold is released
  P-->>O: PaymentCaptured
  O->>S: OrderReadyToShip
  S->>S: book label or courier
  Note over O,P: if anything fails before capture, VoidPayment (key 8f3c:void) releases the hold: no refund
```
