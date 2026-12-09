CREATE TABLE inventory.stock (
  id         UUID PRIMARY KEY,
  tenant_id  VARCHAR(40) NOT NULL,
  sku        VARCHAR(40) NOT NULL,
  available  INT NOT NULL CHECK (available >= 0),
  reserved   INT NOT NULL DEFAULT 0 CHECK (reserved >= 0),
  version    BIGINT NOT NULL DEFAULT 0,
  created_at TIMESTAMPTZ NOT NULL DEFAULT now(), created_by VARCHAR(64) NOT NULL,
  updated_at TIMESTAMPTZ NOT NULL DEFAULT now(), updated_by VARCHAR(64) NOT NULL,
  UNIQUE (tenant_id, sku)                       -- two shops may both sell SKU-1
);
CREATE TABLE inventory.reservation (
  order_id   UUID NOT NULL,
  sku        VARCHAR(40) NOT NULL,
  tenant_id  VARCHAR(40) NOT NULL,
  quantity   INT NOT NULL,
  status     VARCHAR(20) NOT NULL,
  created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  PRIMARY KEY (order_id, sku)
);