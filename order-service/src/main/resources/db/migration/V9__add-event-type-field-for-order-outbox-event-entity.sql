ALTER TABLE orders_outbox_events
    ADD COLUMN event_type VARCHAR(64) NOT NULL;