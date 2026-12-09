# ADR 0006: PostgreSQL is the system database, and we use its integrity features on purpose

- Status: Accepted
- Date: 2026-12-09
- Applies to: order-service, inventory-service, payment-service, storefront-service (pricing, users)

## Context

Every Postgres-backed service needs its data to stay correct under concurrency: two admins saving at the
same moment, two pods handling the same message, a replayed event, a manual SQL fix. Checks in Java run
before the write and cannot see a write another transaction makes at the same moment; only the database
sees both. Step 2.10's rule is that every fact about rows is a named constraint, so the wrong state is
impossible rather than unlikely.

Some of those facts can only be expressed with PostgreSQL features. Using only what every database
supports would keep the schema portable, but several rules would move back into Java and stop holding
under concurrency.

## Decision

PostgreSQL 18 is the system database for every relational store. We use its integrity and data-type
features where they make a rule enforceable, and we contain them:

1. SQL appears only in Flyway migrations and in `adapter/out/persistence`. The domain and application
   layers stay database-free; `ArchitectureTest` (DOMAIN_IS_PURE) enforces this.
2. Prefer JPA/JPQL; use native SQL only when JPQL cannot express the query, and list every native query
   in the table below.
3. Every Postgres-specific rule is covered by a Testcontainers integration test against real Postgres.

### Postgres-specific features in use

| Feature | Where | Why it is worth it | Portable alternative |
| --- | --- | --- | --- |
| Exclusion constraint on a range, with `btree_gist` | `ex_promotion_no_overlap` (pricing), `ex_sales_tax_rate_no_overlap` (orders) | No two promotions or tax rates overlap, even with concurrent writers | Trigger, or a locked check in code |
| Range types and `@>` (`tstzrange`, `daterange`) | Both constraints above; the tax-rate lookup | Half-open periods `[from, to)` stated once, in the database | Two comparisons on two columns |
| Partial unique index (`... WHERE deleted_at IS NULL`) | `ux_price_live` | Soft-deleted rows do not block re-creating a SKU | SQL Server filtered index; Oracle function-based index; MySQL: none |
| `TIMESTAMPTZ`, `UUID`, `NUMERIC`, `CHAR(3)` | All tables | Exact money and rates, unambiguous instants | Same ideas under other type names |
| `JSONB` | `users.customer.default_address` | Flexible address shape without extra tables | JSON column or a child table |
| pgvector | AI search (Phase 7A) | Similarity search next to the data | A separate vector store |
| Native SQL | `PriceJpaRepository.findDeleted`, `PriceJpaRepository.unhide`, `JdbcSalesTaxRates.inForce` | Deleted rows are invisible to JPA; range containment | Rewrite per database |
| Catalog queries | `ConstraintNames` (`pg_constraint`), `StandardColumns` (`information_schema`, standard) | Naming and standard-column rules enforced by tests | Per-database catalog query |
| Error-message format `constraint "name"` | `ConstraintErrors` | Constraint name becomes an error code without a driver dependency | One pattern per database |
| Postgres 18 behaviour: `NOT NULL` recorded as constraints (`contype = 'n'`) | `ConstraintNames` skips them | Error already names the column | Not needed elsewhere |

MongoDB (the catalog module) is a separate store with its own decisions: a partial unique index on
`deleted: false`, and `E11000` errors mapped by index name.

## Consequences

Good:
- Overlaps, duplicate live SKUs and bad periods are impossible, not just unlikely; Step 2.10's
  50-thread test can pass with the code-level checks switched off.
- Error codes come from constraint names, so the API's 409 responses are precise and documented.
- One database product to run, back up, monitor and learn.

Bad:
- Changing the relational database is a project, not a configuration change.
- Developers must know a few Postgres features (exclusion constraints, ranges, partial indexes).
- Managed offerings must provide PostgreSQL 18 with `btree_gist` and pgvector (AWS RDS does).

### Exit cost, if we ever switch

1. Rewrite the Flyway migrations for the new dialect, in a new migration history per service.
2. Replace the 2 exclusion constraints with triggers or locked checks in the adapters.
3. Rewrite the 3 native queries and the 2 catalog queries in `platform-test`.
4. Add the new database's message pattern to `ConstraintErrors`.
5. Move vector search to another store.
6. Run every existing Testcontainers integration test against the new database: they are the
   acceptance test for the switch.

The domain, application services, ports and JPA entities do not change.

## Alternatives considered

- **Portable SQL only.** Rejected: overlap and live-uniqueness rules would move into Java, where they
  fail under concurrent writes, which is the exact case they exist for.
- **An abstraction layer that hides the database (generic repository, query builders).** Rejected: it
  hides the features that make the rules enforceable, and adds code to maintain for a switch that may
  never happen.
- **A different database per service.** Possible later for a service with special needs; each service
  owns its database, so one could change without touching the others. Not justified today.