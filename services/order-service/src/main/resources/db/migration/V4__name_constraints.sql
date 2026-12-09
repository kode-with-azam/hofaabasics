-- Step 2.10: deliberate names for automatically named constraints. Catalog-only change: instant, no data rewritten.
ALTER TABLE orders.orders      RENAME CONSTRAINT orders_pkey                TO pk_orders;
ALTER TABLE orders.order_lines RENAME CONSTRAINT order_lines_pkey           TO pk_order_lines;
ALTER TABLE orders.order_lines RENAME CONSTRAINT order_lines_order_id_fkey  TO fk_order_lines_order;
ALTER TABLE orders.order_lines RENAME CONSTRAINT order_lines_quantity_check TO ck_order_lines_quantity;