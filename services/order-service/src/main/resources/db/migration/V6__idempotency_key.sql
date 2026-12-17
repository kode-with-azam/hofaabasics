CREATE TABLE orders.idempotency_key (
  customer_id  VARCHAR(64) NOT NULL,     -- keys belong to a caller: one customer's key never meets another's
  idem_key     VARCHAR(64) NOT NULL,
  request_hash CHAR(64)    NOT NULL,     -- SHA-256 of the normalized request: same key + different body is refused
  order_id     UUID,                     -- the result, set in the same transaction as the order
  created_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
  expires_at   TIMESTAMPTZ NOT NULL,     -- 24 h; deleted by the cleanup job (Steps 6.10 and 6.13)
  CONSTRAINT pk_idempotency_key PRIMARY KEY (customer_id, idem_key)
);
CREATE INDEX ix_idempotency_key_expires ON orders.idempotency_key (expires_at);