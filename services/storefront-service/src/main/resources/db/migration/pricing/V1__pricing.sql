-- pricing module: the source of truth for what a SKU costs
CREATE TABLE pricing.price (
  id           UUID        PRIMARY KEY,
  tenant_id    VARCHAR(40) NOT NULL,
  sku          VARCHAR(40) NOT NULL,
  list_cents   BIGINT      NOT NULL CHECK (list_cents >= 0),
  sale_cents   BIGINT      CHECK (sale_cents >= 0),
  currency     CHAR(3)     NOT NULL DEFAULT 'CAD',
  version      BIGINT      NOT NULL DEFAULT 0,
  created_at   TIMESTAMPTZ NOT NULL DEFAULT now(), created_by VARCHAR(64) NOT NULL,
  updated_at   TIMESTAMPTZ NOT NULL DEFAULT now(), updated_by VARCHAR(64) NOT NULL,
  deleted_at   TIMESTAMPTZ,                     -- soft delete (Step 2.7)
  deleted_by   VARCHAR(64)
);
-- one live price per SKU per shop; deleted rows do not block re-creating the SKU
CREATE UNIQUE INDEX ux_price_live ON pricing.price (tenant_id, sku) WHERE deleted_at IS NULL;