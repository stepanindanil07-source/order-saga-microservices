ALTER TABLE orders
    ADD COLUMN reserved_at TIMESTAMP,
    ADD COLUMN cancellation_type VARCHAR(32);

UPDATE orders
SET reserved_at = CURRENT_TIMESTAMP
WHERE order_status = 'RESERVED'
  AND reserved_at IS NULL;


