# Inside one charge: the payment adapter's resilience

From the build guide: Phase 7. Resilience: timeouts, retry + backoff, circuit breaker, bulkhead, graceful degradation → Step 7.6 Put them together in the payment adapter.

```mermaid
sequenceDiagram
  participant S as Saga handler
  participant BH as Bulkhead
  participant CB as Circuit breaker
  participant RT as Retry
  participant TL as Time limiter
  participant P as Payment provider
  S->>BH: charge(order)
  alt no free slot
    BH-->>S: BulkheadFullException, fallback DEFERRED
  else slot free
    BH->>CB: call
    alt breaker OPEN
      CB-->>S: CallNotPermitted, fallback DEFERRED
    else CLOSED or HALF_OPEN
      CB->>RT: call
      loop up to 3 attempts with exponential backoff and jitter
        RT->>TL: call
        TL->>P: POST /v1/charges, Idempotency-Key = orderId
        P-->>TL: 200, or 503, or too slow
      end
      RT-->>CB: success or the final failure (the breaker counts it)
      CB-->>S: result
    end
  end
```
