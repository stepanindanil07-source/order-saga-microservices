CREATE TABLE orders_outbox_events (
                                      id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                                      event_id       UUID NOT NULL UNIQUE,
                                      order_id       BIGINT NOT NULL,
                                      payload        TEXT NOT NULL,
                                      status         VARCHAR(32) NOT NULL,
                                      attempt_count  INTEGER NOT NULL DEFAULT 0,
                                      locked_until   TIMESTAMP WITH TIME ZONE,
                                      published_at   TIMESTAMP WITH TIME ZONE,

                                      CONSTRAINT chk_orders_outbox_status
                                          CHECK (status IN ('PENDING', 'PUBLISHED', 'FAILED'))
);

CREATE INDEX idx_outbox_status_locked_until
    ON orders_outbox_events (status, locked_until);

CREATE INDEX idx_outbox_order_id
    ON orders_outbox_events (order_id);
