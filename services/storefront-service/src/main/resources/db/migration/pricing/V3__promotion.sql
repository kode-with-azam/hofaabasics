-- btree_gist lets a GiST index compare plain columns (tenant_id, sku) with "=",
-- so one constraint can say "same shop AND same SKU AND overlapping period".
-- It is a trusted extension: the service's own database role may create it.
CREATE EXTENSION IF NOT EXISTS btree_gist;

CREATE TABLE pricing.promotion (
  id          UUID        PRIMARY KEY,
  tenant_id   VARCHAR(40) NOT NULL,
  sku         VARCHAR(40) NOT NULL,
  sale_cents  BIGINT      NOT NULL CHECK (sale_cents >= 0),
  starts_at   TIMESTAMPTZ NOT NULL,                  -- included
  ends_at     TIMESTAMPTZ NOT NULL,                  -- excluded: [starts_at, ends_at)
  version     BIGINT      NOT NULL DEFAULT 0,
  created_at  TIMESTAMPTZ NOT NULL DEFAULT now(), created_by VARCHAR(64) NOT NULL,
  updated_at  TIMESTAMPTZ NOT NULL DEFAULT now(), updated_by VARCHAR(64) NOT NULL,
  deleted_at  TIMESTAMPTZ,                           -- soft delete, Step 2.7
  deleted_by  VARCHAR(64),

  CONSTRAINT ck_promotion_period CHECK (ends_at > starts_at),

  -- No two LIVE promotions for the same SKU in the same shop may overlap in time.
  -- The WHERE makes it partial, like ux_price_live: a deleted promotion blocks nothing.
  CONSTRAINT ex_promotion_no_overlap EXCLUDE USING gist (
    tenant_id                     WITH =,
    sku                           WITH =,
    tstzrange(starts_at, ends_at) WITH &&      -- && means "the two ranges overlap"
  ) WHERE (deleted_at IS NULL)
);