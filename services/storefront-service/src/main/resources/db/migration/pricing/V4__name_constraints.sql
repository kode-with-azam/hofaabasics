-- Step 2.10: deliberate names for automatically named constraints.
ALTER TABLE pricing.price         RENAME CONSTRAINT price_pkey                 TO pk_price;
ALTER TABLE pricing.price         RENAME CONSTRAINT price_list_cents_check     TO ck_price_list_cents;
ALTER TABLE pricing.price         RENAME CONSTRAINT price_sale_cents_check     TO ck_price_sale_cents;
ALTER TABLE pricing.revinfo       RENAME CONSTRAINT revinfo_pkey               TO pk_revinfo;
ALTER TABLE pricing.price_history RENAME CONSTRAINT price_history_pkey         TO pk_price_history;
ALTER TABLE pricing.price_history RENAME CONSTRAINT price_history_rev_fkey     TO fk_price_history_revinfo;
ALTER TABLE pricing.promotion     RENAME CONSTRAINT promotion_pkey             TO pk_promotion;
ALTER TABLE pricing.promotion     RENAME CONSTRAINT promotion_sale_cents_check TO ck_promotion_sale_cents;