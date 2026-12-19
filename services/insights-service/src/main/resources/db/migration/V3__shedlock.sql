-- Step 6.11d: the platform's lock table (Step 6.10) for insights-service's scheduled jobs
CREATE TABLE audit.shedlock (
  name       VARCHAR(64)  NOT NULL,
  lock_until TIMESTAMP    NOT NULL,
  locked_at  TIMESTAMP    NOT NULL,
  locked_by  VARCHAR(255) NOT NULL,
  CONSTRAINT pk_shedlock PRIMARY KEY (name)
);