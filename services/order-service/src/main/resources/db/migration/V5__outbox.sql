CREATE TABLE orders.outbox (
  id             UUID         NOT NULL,          -- the envelope's eventId: one row per event
  aggregate_id   VARCHAR(64)  NOT NULL,          -- becomes the Kafka key (the order ID)
  event_type     VARCHAR(100) NOT NULL,
  topic          VARCHAR(100) NOT NULL,
  payload        JSONB        NOT NULL,          -- the whole envelope, ready to send
  correlation_id VARCHAR(64),                    -- the request that caused it; the relay copies it into a Kafka header
  created_at     TIMESTAMPTZ  NOT NULL DEFAULT now(),
  published_at   TIMESTAMPTZ,                    -- NULL until the relay has sent it
  attempts       INT          NOT NULL DEFAULT 0,
  last_error     VARCHAR(500),
  CONSTRAINT pk_outbox PRIMARY KEY (id)
);

-- Only the unpublished rows, oldest first: exactly what the relay asks for, and the index stays tiny
CREATE INDEX ix_outbox_unpublished ON orders.outbox (created_at) WHERE published_at IS NULL;