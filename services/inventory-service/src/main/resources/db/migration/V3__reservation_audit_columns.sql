-- Step 2.6: reservations change on their own (released, confirmed), so they need the audit columns.
-- Adding a column with a constant DEFAULT is instant in Postgres (no table rewrite).
-- The defaults only fill rows that already exist; afterwards the application must set the actor itself.
ALTER TABLE inventory.reservation
  ADD COLUMN created_by VARCHAR(64) NOT NULL DEFAULT 'system:migration',
  ADD COLUMN updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  ADD COLUMN updated_by VARCHAR(64) NOT NULL DEFAULT 'system:migration';

-- Same rule as every other table: who did it must come from the code (AuditorAware), never from a default
ALTER TABLE inventory.reservation
  ALTER COLUMN created_by DROP DEFAULT,
  ALTER COLUMN updated_by DROP DEFAULT;