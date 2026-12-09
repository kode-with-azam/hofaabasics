CREATE TABLE payment.payment (
  id               UUID PRIMARY KEY,
  tenant_id        VARCHAR(40) NOT NULL,
  order_id         UUID NOT NULL UNIQUE,        -- one payment per order; no foreign key to another service
  amount_cents     BIGINT NOT NULL,
  status           VARCHAR(20) NOT NULL,
  provider_ref     VARCHAR(100),
  version          BIGINT NOT NULL DEFAULT 0,
  created_at       TIMESTAMPTZ NOT NULL DEFAULT now(), created_by VARCHAR(64) NOT NULL,
  updated_at       TIMESTAMPTZ NOT NULL DEFAULT now(), updated_by VARCHAR(64) NOT NULL
);