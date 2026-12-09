-- Step 2.10: deliberate names for automatically named constraints.
ALTER TABLE users.customer RENAME CONSTRAINT customer_pkey TO pk_customer;