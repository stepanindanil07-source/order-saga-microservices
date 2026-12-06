CREATE TABLE payment_processed_events (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    event_id     UUID        NOT NULL UNIQUE,
    event_type   VARCHAR(64) NOT NULL,
    order_id     BIGINT      NOT NULL,
    processed_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX idx_payment_proc_event_id  ON payment_processed_events (event_id);
CREATE INDEX idx_payment_proc_order_id  ON payment_processed_events (order_id);
