ALTER TABLE orders
    ADD COLUMN reservation_release_pending
        BOOLEAN NOT NULL DEFAULT FALSE;