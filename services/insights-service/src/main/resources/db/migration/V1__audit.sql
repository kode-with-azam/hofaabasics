-- Step 6.11: the audit trail. Append-only, partitioned by month, hash-chained per shop.
CREATE SCHEMA IF NOT EXISTS audit;

CREATE TABLE audit.audit_entry (
  id             UUID         NOT NULL,          -- the event's eventId: a redelivery hits the same key
  tenant_id      VARCHAR(40)  NOT NULL,
  occurred_at    TIMESTAMPTZ  NOT NULL,
  actor_id       VARCHAR(64)  NOT NULL,          -- token subject, or system:<service>
  actor_type     VARCHAR(10)  NOT NULL,          -- USER, STAFF, SUPPORT, SYSTEM, API_KEY
  action         VARCHAR(60)  NOT NULL,          -- PRICE_CHANGED, PAYMENT_REFUNDED, ...
  resource_type  VARCHAR(40)  NOT NULL,
  resource_id    VARCHAR(100),
  outcome        VARCHAR(10)  NOT NULL,          -- SUCCESS, DENIED, FAILED
  source_service VARCHAR(40)  NOT NULL,
  correlation_id VARCHAR(64),
  details        JSONB,
  prev_hash      CHAR(64),                       -- NULL only for a shop's first entry
  hash           CHAR(64)     NOT NULL,          -- sha256(prev_hash || canonical entry), Step 6.11b
  CONSTRAINT pk_audit_entry PRIMARY KEY (id, occurred_at)   -- a partitioned table's key must include the partition column
) PARTITION BY RANGE (occurred_at);

CREATE INDEX ix_audit_entry_tenant_time ON audit.audit_entry (tenant_id, occurred_at DESC);
CREATE INDEX ix_audit_entry_resource    ON audit.audit_entry (tenant_id, resource_type, resource_id, occurred_at DESC);
CREATE INDEX ix_audit_entry_actor       ON audit.audit_entry (tenant_id, actor_id, occurred_at DESC);

-- This month and the next three. Step 6.13's job keeps creating months ahead and drops the oldest.
DO $$
DECLARE first_month date := date_trunc('month', now())::date;
        m date;
BEGIN
  FOR i IN 0..3 LOOP
    m := (first_month + make_interval(months => i))::date;
    EXECUTE format('CREATE TABLE audit.audit_entry_%s PARTITION OF audit.audit_entry FOR VALUES FROM (%L) TO (%L)',
                   to_char(m, 'YYYY_MM'), m, (m + interval '1 month')::date);
  END LOOP;
END $$;

-- Append-only: nobody updates or deletes an entry, not even this service's own user.
CREATE FUNCTION audit.reject_change() RETURNS trigger LANGUAGE plpgsql AS
$$ BEGIN RAISE EXCEPTION 'audit entries are append-only'; END $$;

CREATE TRIGGER trg_audit_entry_append_only BEFORE UPDATE OR DELETE ON audit.audit_entry
  FOR EACH ROW EXECUTE FUNCTION audit.reject_change();

-- The latest hash per shop. The consumer locks this row while it appends, so one shop's chain is written in order.
CREATE TABLE audit.chain_head (
  tenant_id  VARCHAR(40)  NOT NULL,
  last_id    UUID         NOT NULL,
  last_hash  CHAR(64)     NOT NULL,
  updated_at TIMESTAMPTZ  NOT NULL DEFAULT now(),
  CONSTRAINT pk_chain_head PRIMARY KEY (tenant_id)
);