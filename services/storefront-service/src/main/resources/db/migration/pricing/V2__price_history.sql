-- Envers: one row per revision (who, when, which shop), one history row per change to a price
CREATE SEQUENCE pricing.revinfo_seq INCREMENT BY 50;

CREATE TABLE pricing.revinfo (
  rev       BIGINT PRIMARY KEY,
  revtstmp  BIGINT      NOT NULL,          -- epoch milliseconds
  actor     VARCHAR(64) NOT NULL,          -- token subject or system:<service>
  tenant_id VARCHAR(40) NOT NULL
);

CREATE TABLE pricing.price_history (
  id          UUID     NOT NULL,
  rev         BIGINT   NOT NULL REFERENCES pricing.revinfo(rev),
  revtype     SMALLINT,                    -- 0 insert, 1 update, 2 delete
  sku         VARCHAR(40),
  list_cents  BIGINT,
  sale_cents  BIGINT,
  deleted_at  TIMESTAMPTZ,
  deleted_by  VARCHAR(64),
  PRIMARY KEY (id, rev)
);