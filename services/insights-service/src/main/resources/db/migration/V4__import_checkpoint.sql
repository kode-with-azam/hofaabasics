-- Step 6.11d: how far each outside source has been imported, so a restart neither misses nor re-reads a month
CREATE TABLE audit.import_checkpoint (
  source     VARCHAR(40)  NOT NULL,
  read_until TIMESTAMPTZ  NOT NULL,
  updated_at TIMESTAMPTZ  NOT NULL DEFAULT now(),
  CONSTRAINT pk_import_checkpoint PRIMARY KEY (source)
);