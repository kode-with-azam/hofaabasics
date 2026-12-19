-- Step 6.11c: the platform's outbox (Steps 6.4, 6.11c) and lock table (Step 6.10) for storefront-service
CREATE TABLE pricing.outbox (
  id             UUID         NOT NULL,          -- the envelope's eventId: one row per event
  aggregate_id   VARCHAR(64)  NOT NULL,          -- becomes the Kafka key
  event_type     VARCHAR(100) NOT NULL,
  topic          VARCHAR(100) NOT NULL,
  payload        JSONB        NOT NULL,          -- the whole envelope, ready to send
  correlation_id VARCHAR(64),
  created_at     TIMESTAMPTZ  NOT NULL DEFAULT now(),
  published_at   TIMESTAMPTZ,                    -- NULL until the relay has sent it
  attempts       INT          NOT NULL DEFAULT 0,
  last_error     VARCHAR(500),
  CONSTRAINT pk_outbox PRIMARY KEY (id)
);
CREATE INDEX ix_outbox_unpublished ON pricing.outbox (created_at) WHERE published_at IS NULL;

CREATE TABLE pricing.shedlock (
  name       VARCHAR(64)  NOT NULL,
  lock_until TIMESTAMP    NOT NULL,
  locked_at  TIMESTAMP    NOT NULL,
  locked_by  VARCHAR(255) NOT NULL,
  CONSTRAINT pk_shedlock PRIMARY KEY (name)
);