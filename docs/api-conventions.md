# API conventions

Every Hofaabasics REST API follows these rules. Decided in Step 1.5, enforced by the platform starter
(Steps 1.8 and 1.9) and by the contract check in CI (Phase 15).

## Paths and methods
- Plural nouns, no verbs: `/api/orders`, `/api/products/{sku}`.
- An action that is not create/read/update/delete is a sub-resource: `POST /api/orders/{id}/cancellation`.
- `POST` that creates returns **201** with a `Location` header pointing at the new resource.
- Work that finishes later returns **202** with a status URL (Phase 9).
- `/internal/**` paths are for service-to-service calls only; the gateway never routes them.

## Values
- Money is always an object: `{ "amountCents": 12999, "currency": "CAD" }`. Never a decimal number, never a double.
- Times are ISO-8601 in UTC: `2026-12-03T22:10:00Z`.
- IDs are opaque strings to clients (UUIDs today; clients must not parse them).

## Errors: RFC 9457 Problem Details, one format everywhere
- `Content-Type: application/problem+json`.
- Fields: `type`, `title`, `status`, `detail`, `instance`, plus our own `code` (a stable value the UI switches on,
  e.g. `OUT_OF_STOCK`) and `correlationId` (so support can find the logs).
- Validation errors (400) add a `fieldErrors` list: one entry per invalid field.
- Never a stack trace, a SQL message or a class name in a response.
- Services only throw typed exceptions; the platform's single handler turns them into Problem Details (Step 1.9).

## Paging
- Lists a customer scrolls (feeds, "My orders"): **cursor** paging, `?limit=20&after=<cursor>`.
  The cursor is opaque (base64 of the last row's sort key); the response carries `nextCursor`.
  Offset paging gets slower as the offset grows, and rows shift while new orders arrive.
- Admin tables that need page numbers: **offset** paging, `?page=0&size=20`.
- `size`/`limit` defaults to 20 and is capped at 100; a bigger request gets 100, not an error.
- Every list endpoint returns the shared page shape (Step 1.8).

## Versioning (Spring Boot 4 built-in API versioning)
- Header: `API-Version: 1.0`. Missing header means the default version.
- A new version only for a **breaking** change: removing or renaming a field, changing a type or meaning.
  Adding an optional field is not breaking.
- The old version is marked deprecated (`Deprecation` and `Sunset` response headers) and removed after the published date.

## Contracts
- Every service exports its OpenAPI document to `contracts/openapi/<service>.json` on every build.
- CI compares it with `main`; a breaking change without a new version fails the build (Phase 15).