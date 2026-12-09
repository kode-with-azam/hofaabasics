-- Step 2.10: deliberate names for automatically named constraints.
ALTER TABLE inventory.stock       RENAME CONSTRAINT stock_pkey              TO pk_stock;
ALTER TABLE inventory.stock       RENAME CONSTRAINT stock_tenant_id_sku_key TO uk_stock_tenant_sku;
ALTER TABLE inventory.stock       RENAME CONSTRAINT stock_available_check   TO ck_stock_available;
ALTER TABLE inventory.stock       RENAME CONSTRAINT stock_reserved_check    TO ck_stock_reserved;
ALTER TABLE inventory.reservation RENAME CONSTRAINT reservation_pkey        TO pk_reservation;