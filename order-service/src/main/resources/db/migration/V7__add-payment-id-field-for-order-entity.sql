ALTER TABLE orders
    ADD COLUMN payment_id BIGINT,
    ADD CONSTRAINT chk_orders_payment_id_positive
        CHECK (payment_id IS NULL OR payment_id >= 1);