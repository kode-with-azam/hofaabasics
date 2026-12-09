-- Step 2.10: give automatically named constraints deliberate names.
-- A rename changes only the catalog: instant, no data rewritten, safe on a live database.
-- Renaming a primary key or unique constraint also renames the index behind it.
ALTER TABLE payment.payment RENAME CONSTRAINT payment_pkey         TO pk_payment;
ALTER TABLE payment.payment RENAME CONSTRAINT payment_order_id_key TO uk_payment_order_id;