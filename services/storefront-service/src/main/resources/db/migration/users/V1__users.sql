-- users module: profile data Keycloak does not hold; id = the token's subject
CREATE TABLE users.customer (
  id              VARCHAR(64) PRIMARY KEY,
  tenant_id       VARCHAR(40) NOT NULL,
  display_name    VARCHAR(100) NOT NULL,
  email           VARCHAR(200) NOT NULL,
  default_address JSONB,
  version         BIGINT NOT NULL DEFAULT 0,
  created_at      TIMESTAMPTZ NOT NULL DEFAULT now(), created_by VARCHAR(64) NOT NULL,
  updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(), updated_by VARCHAR(64) NOT NULL,
  deleted_at      TIMESTAMPTZ,                  -- account closed; personal data erased later (Phase 34)
  deleted_by      VARCHAR(64)
);