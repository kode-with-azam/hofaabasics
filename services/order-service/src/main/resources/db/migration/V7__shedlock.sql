-- Step 6.10: one row per scheduled job. The instance that updates the row holds that job's lock until lock_until.
CREATE TABLE orders.shedlock (
  name       VARCHAR(64)  NOT NULL,     -- the @SchedulerLock name
  lock_until TIMESTAMP    NOT NULL,     -- database time (usingDbTime), so the instances' clocks don't matter
  locked_at  TIMESTAMP    NOT NULL,
  locked_by  VARCHAR(255) NOT NULL,     -- which instance took it last
  CONSTRAINT pk_shedlock PRIMARY KEY (name)
);