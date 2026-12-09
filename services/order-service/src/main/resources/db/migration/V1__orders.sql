-- tenant_id and the created_/updated_ columns are the standard columns (Step 2.6)
CREATE TABLE orders.orders (
  id            UUID PRIMARY KEY,
  tenant_id     VARCHAR(40)  NOT NULL,          -- always 'hofaa' until Phase S1
  customer_id   VARCHAR(64)  NOT NULL,
  status        VARCHAR(20)  NOT NULL,
  total_cents   BIGINT       NOT NULL,
  currency      CHAR(3)      NOT NULL DEFAULT 'CAD',
  version       BIGINT       NOT NULL DEFAULT 0,
  created_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
  created_by    VARCHAR(64)  NOT NULL,
  updated_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
  updated_by    VARCHAR(64)  NOT NULL
);
CREATE TABLE orders.order_lines (
  id           UUID PRIMARY KEY,
  tenant_id    VARCHAR(40) NOT NULL,
  order_id     UUID NOT NULL REFERENCES orders.orders(id),
  sku          VARCHAR(40) NOT NULL,           -- no foreign key: products live in another service
  quantity     INT NOT NULL CHECK (quantity > 0),
  unit_cents   BIGINT NOT NULL
);
CREATE INDEX ix_orders_customer ON orders.orders(tenant_id, customer_id, created_at DESC);