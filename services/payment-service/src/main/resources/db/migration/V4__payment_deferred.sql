-- Step 7.7a: a payment we could not ask the provider about waits as DEFERRED; DeferredPaymentsJob tries it again.
ALTER TABLE payment.payment
  ADD COLUMN currency        CHAR(3)      NOT NULL DEFAULT 'CAD',   -- the job charges from this row alone
  ADD COLUMN attempts        INT          NOT NULL DEFAULT 0,       -- provider calls that ended "unreachable"
  ADD COLUMN next_attempt_at TIMESTAMPTZ,                           -- when the job may try again
  ADD COLUMN last_error      VARCHAR(300);                          -- why the last attempt could not finish

-- the job's query: due rows that are not finished yet
CREATE INDEX ix_payment_retry ON payment.payment (next_attempt_at) WHERE status IN ('PENDING', 'DEFERRED');