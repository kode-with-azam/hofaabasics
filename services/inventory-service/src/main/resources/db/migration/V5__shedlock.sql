-- Step 6.13: the platform's lock table (Step 6.10), so the nightly retention job runs on one instance only
CREATE TABLE inventory.shedlock (
  name       VARCHAR(64)  NOT NULL,
  lock_until TIMESTAMP    NOT NULL,
  locked_at  TIMESTAMP    NOT NULL,
  locked_by  VARCHAR(255) NOT NULL,
  CONSTRAINT pk_shedlock PRIMARY KEY (name)
);