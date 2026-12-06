ALTER TABLE orders_outbox_events
    DROP CONSTRAINT chk_orders_outbox_status;

ALTER TABLE orders_outbox_events
    ADD CONSTRAINT chk_orders_outbox_status
        CHECK (status IN ('NEW', 'PROCESSING', 'SENT'));
