ALTER TABLE reservations
    DROP CONSTRAINT chk_reservations_status;

ALTER TABLE reservations
    ADD CONSTRAINT chk_reservations_status
        CHECK (reservation_status IN ('ACTIVE', 'RELEASED', 'REJECTED'));

CREATE TABLE warehouse_outbox_events
(
    id            BIGSERIAL   NOT NULL,
    event_id      UUID        NOT NULL,
    event_type    VARCHAR(50),
    order_id      BIGINT,
    payload       TEXT,
    status        VARCHAR(20),
    attempt_count INTEGER,
    locked_until  TIMESTAMPTZ,
    published_at  TIMESTAMPTZ,

    CONSTRAINT pk_warehouse_outbox_events PRIMARY KEY (id),
    CONSTRAINT uq_warehouse_outbox_events_event_id UNIQUE (event_id),
    CONSTRAINT chk_warehouse_outbox_events_event_type
        CHECK (event_type IN ('STOCK_RESERVED', 'STOCK_RESERVATION_FAILED')),
    CONSTRAINT chk_warehouse_outbox_events_status
        CHECK (status IN ('NEW', 'SENT', 'PROCESSING'))
);

CREATE INDEX idx_warehouse_outbox_events_status
    ON warehouse_outbox_events (status)
    WHERE status = 'NEW';
