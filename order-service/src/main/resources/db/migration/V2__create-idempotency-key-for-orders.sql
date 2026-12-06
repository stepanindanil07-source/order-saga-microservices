ALTER TABLE orders
    ADD COLUMN idempotency_key VARCHAR(100);

CREATE UNIQUE INDEX uq_orders_customer_idempotency_key
    ON orders (customer_id, idempotency_key);
