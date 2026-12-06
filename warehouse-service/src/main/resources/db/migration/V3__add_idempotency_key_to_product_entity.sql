ALTER TABLE warehouse_products
    ADD COLUMN idempotency_key VARCHAR(100);

CREATE UNIQUE INDEX uq_warehouse_products_idempotency_key
    ON warehouse_products (idempotency_key);