-- Step 6.13: how far each shop's chain has been verified; the chain check continues from here,
-- and old partitions may be dropped only when every entry in them is at or before this point
CREATE TABLE audit.chain_checkpoint (
  tenant_id     VARCHAR(40) CONSTRAINT pk_chain_checkpoint PRIMARY KEY,
  verified_seq  BIGINT      NOT NULL,
  verified_hash CHAR(64)    NOT NULL,
  verified_at   TIMESTAMPTZ NOT NULL DEFAULT now()
);