CREATE TABLE processed_events (
                                  id           BIGSERIAL PRIMARY KEY,
                                  event_id     UUID NOT NULL,
                                  event_type   VARCHAR(100) NOT NULL,
                                  order_id     BIGINT NOT NULL,
                                  processed_at TIMESTAMPTZ NOT NULL,

                                  CONSTRAINT uq_processed_events_event_id
                                      UNIQUE (event_id)
);

CREATE INDEX idx_processed_events_order_id
    ON processed_events (order_id);