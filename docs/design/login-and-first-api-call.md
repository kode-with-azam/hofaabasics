# Browser login and the first API call

From the build guide: Phase 3. Security with Keycloak → Step 3.2 Make every service a resource server.

```mermaid
sequenceDiagram
  autonumber
  actor U as Shopper
  participant A as Angular app
  participant K as Keycloak
  participant G as Gateway
  participant O as order-service
  U->>A: Click Log in
  A->>A: Create code_verifier and code_challenge (PKCE)
  A->>K: Redirect to the login page with code_challenge
  U->>K: Username and password, typed on Keycloak's page (the app never sees them)
  Note over U,K: HTTPS encrypts the whole request, password included
  K->>K: Check against the stored salted hash (Argon2 or PBKDF2)
  K-->>A: Redirect back with an authorization code
  A->>K: POST token endpoint with code and code_verifier
  K-->>A: Access token (5 min) and refresh token
  A->>G: POST /api/orders with Authorization Bearer token
  G->>G: Check signature, issuer and expiry, rate limit by user
  G->>O: Forward the request with the same token
  O->>O: Validate the token again, customerId = token sub
  O-->>A: 201 Created (through the gateway)
```
