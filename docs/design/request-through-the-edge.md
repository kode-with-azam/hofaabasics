# One request through the edge

From the build guide: Phase 4. Edge: Envoy, API gateway, correlation ID, rate limiting → Step 4.4 Envoy in front (and why not NGINX).

```mermaid
sequenceDiagram
  autonumber
  participant B as Browser
  participant E as Envoy
  participant G as Gateway
  participant R as Redis
  participant C as storefront-service
  B->>E: GET /api/products/LAP-001
  E->>E: Flood cap, overwrite X-Real-IP, append to X-Forwarded-For, set X-Correlation-Id if missing
  E->>G: Forward with X-Correlation-Id
  G->>R: Take a token from the bucket for this user or IP
  alt over the limit
    G-->>B: 429 Too Many Requests
  else allowed
    G->>C: Route by path, same correlation ID
    C->>C: Put the correlation ID in MDC, so every log line has it
    C-->>G: 200 with X-Correlation-Id
    G-->>B: 200
  end
```
