ALTER TABLE reservations
    ADD CONSTRAINT uq_reservations_order_id
        UNIQUE (order_id);