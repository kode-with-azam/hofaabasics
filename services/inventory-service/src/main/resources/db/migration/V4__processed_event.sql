-- Step 6.7: one row per (consumer, event) handled. Written in the same transaction as the consumer's change,
-- so a redelivered event finds its row and does nothing.
CREATE TABLE inventory.processed_event (
  consumer     VARCHAR(60)  NOT NULL,     -- one service can have several consumers of the same event
  event_id     UUID         NOT NULL,     -- the envelope's eventId
  processed_at TIMESTAMPTZ  NOT NULL DEFAULT now(),
  CONSTRAINT pk_processed_event PRIMARY KEY (consumer, event_id)
);
CREATE INDEX ix_processed_event_processed_at ON inventory.processed_event (processed_at);   -- retention (Step 6.13)