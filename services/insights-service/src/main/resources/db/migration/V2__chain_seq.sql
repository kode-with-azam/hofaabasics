-- Step 6.11b: the entry's position in its shop's chain. The hash covers it, so a reordered or missing entry is detected.
ALTER TABLE audit.audit_entry ADD COLUMN chain_seq BIGINT NOT NULL;
ALTER TABLE audit.chain_head  ADD COLUMN last_seq  BIGINT NOT NULL;
CREATE INDEX ix_audit_entry_chain ON audit.audit_entry (tenant_id, chain_seq);