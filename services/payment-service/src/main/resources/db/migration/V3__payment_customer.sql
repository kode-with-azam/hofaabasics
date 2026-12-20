-- Step 7.1: who placed the order, so GET /api/payments/{orderId} answers only that customer
ALTER TABLE payment.payment ADD COLUMN customer_id VARCHAR(64) NOT NULL;