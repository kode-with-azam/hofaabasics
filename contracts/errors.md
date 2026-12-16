# Error codes

Every error is RFC 9457 Problem Details (`application/problem+json`) with `type`, `title`, `status`, `detail`,
`instance` (the path), `code` and, when known, `correlationId`. The UI switches on `code`, never on the text.

| Cause | Status | Code |
| --- | --- | --- |
| Bean Validation failed, bad JSON, bad cursor | 400 | `VALIDATION_FAILED` (with `fieldErrors`), `MALFORMED_REQUEST`, `INVALID_CURSOR` |
| No or invalid token | 401 | `UNAUTHENTICATED` |
| Role, permission, plan or suspension | 403 | `FORBIDDEN`, `FEATURE_NOT_IN_PLAN`, `ACCOUNT_SUSPENDED` |
| Not found, or belongs to another shop or customer | 404 | `NOT_FOUND`, `PRODUCT_NOT_FOUND`, `ORDER_NOT_FOUND` (never 403 here: do not reveal that it exists) |
| Business conflict, lost update | 409 | `OUT_OF_STOCK`, `PRICE_CHANGED`, `LIMIT_REACHED`, `CONCURRENT_UPDATE`, `ORDER_STATE_CONFLICT` |
| A database constraint refused the change | 409 | `SKU_EXISTS` (a live product or price already has this SKU), `PROMOTION_OVERLAPS` (another promotion covers part of the period), `PROMOTION_PERIOD_INVALID` (ends before it starts), `DATA_CONFLICT` (a constraint with no specific code yet) |
| `If-Match` no longer current | 412 | `STALE_EDIT` |
| Upload too large | 413 | `PAYLOAD_TOO_LARGE` |
| Valid request the rules refuse | 422 | `MINIMUM_ORDER`, `IDEMPOTENCY_KEY_REUSED`, `EMPTY_ORDER`, `UNKNOWN_PRODUCT` |
| Rate limit | 429 | `RATE_LIMITED` with `Retry-After` |
| Dependency down, circuit open, bulkhead full | 503 | `DEPENDENCY_UNAVAILABLE` with `Retry-After` |
| Anything else | 500 | `INTERNAL_ERROR` |

Logging: 4xx are the client's problem, logged at INFO without a stack trace; 5xx are ours, logged once at ERROR
with the stack trace and the correlation ID. Never log and rethrow.