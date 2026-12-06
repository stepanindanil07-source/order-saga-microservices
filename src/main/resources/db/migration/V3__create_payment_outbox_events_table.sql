CREATE TABLE payment_outbox_events (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    event_id      UUID        NOT NULL UNIQUE,
    order_id      BIGINT      NOT NULL,
    payload       TEXT        NOT NULL,
    event_type    VARCHAR(64) NOT NULL,
    status        VARCHAR(32) NOT NULL DEFAULT 'NEW',
    attempt_count INTEGER     NOT NULL DEFAULT 0,
    locked_until  TIMESTAMP WITH TIME ZONE,
    published_at  TIMESTAMP WITH TIME ZONE,

    CONSTRAINT chk_payment_outbox_status
        CHECK (status IN ('NEW', 'PROCESSING', 'SENT'))
);

CREATE INDEX idx_payment_outbox_status_locked ON payment_outbox_events (status, locked_until);
CREATE INDEX idx_payment_outbox_order_id      ON payment_outbox_events (order_id);
