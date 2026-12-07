# Choreographed shipping saga

From the build guide: Phase 21. Choreographed shipping saga → Step 21.2 Who reacts to what.

```mermaid
sequenceDiagram
  autonumber
  participant O as order-service
  participant S as shipping-service
  participant C as Carrier API
  participant P as payment-service
  participant I as inventory-service
  participant N as notification-service
  O->>S: OrderReadyToShip (orders.events, after PaymentCaptured)
  S->>C: POST /v1/shipments
  alt carrier accepts
    C-->>S: tracking number
    S->>O: ShipmentCreated (shipping.events)
    S->>N: ShipmentCreated
    O->>O: Status SHIPPED
  else carrier keeps failing after retries
    S->>P: ShipmentFailed
    S->>I: ShipmentFailed
    S->>O: ShipmentFailed
    P->>P: Refund
    P->>O: PaymentRefunded (payment.events)
    P->>N: PaymentRefunded
    I->>I: Release the reservation
    O->>O: Status REFUNDED
  end
  Note over O,N: Every arrow is an event on Kafka, no service owns the whole flow
```
