# Outbox: from order to Kafka

From the build guide: Phase 6. Events: Kafka, outbox, idempotency key, competing consumers, dead letter queue → Step 6.5 Outbox relay (publishes the rows).

```mermaid
sequenceDiagram
  autonumber
  participant API as order-service API
  participant DB as orders DB
  participant Relay as OutboxRelay
  participant K as Kafka
  participant N as notification-service
  participant NR as Redis
  API->>DB: BEGIN
  API->>DB: INSERT orders and order_lines
  API->>DB: INSERT outbox row (OrderPlaced)
  API->>DB: COMMIT
  Note over API: 201 to the customer; Kafka was never on this path
  loop every 500 ms
    Relay->>DB: SELECT unpublished rows FOR UPDATE SKIP LOCKED LIMIT 100
    Relay->>K: send orders.events, key = orderId
    K-->>Relay: ack (acks=all)
    Relay->>DB: UPDATE outbox SET published_at = now()
  end
  K->>N: OrderPlaced (at least once)
  N->>NR: SET notif:eventId NX
  alt first time
    N->>N: Send the email
  else duplicate delivery
    N->>N: Skip
  end
```
