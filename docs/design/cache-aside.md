# Cache aside

From the build guide: Phase 5. Cache aside with Redis → How cache aside works.

```mermaid
sequenceDiagram
  participant C as storefront-service (catalog)
  participant R as Redis
  participant M as MongoDB
  C->>R: GET hofaa:v1:product::LAP-001
  alt hit
    R-->>C: ProductView
  else miss
    R-->>C: nothing
    C->>M: find product LAP-001
    M-->>C: document
    C->>R: SET with TTL (plus jitter)
  end
  Note over C,M: On update: write MongoDB first, then DELETE the Redis key
```
