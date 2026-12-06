ALTER TABLE orders
    ADD COLUMN payment_pending_at TIMESTAMP;

UPDATE orders
SET payment_pending_at = CURRENT_TIMESTAMP
WHERE order_status = 'PAYMENT_PENDING'
  AND payment_pending_at IS NULL;