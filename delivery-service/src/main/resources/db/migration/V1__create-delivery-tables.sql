CREATE TABLE shipments
(
    id            BIGSERIAL PRIMARY KEY,
    order_id      BIGINT      NOT NULL,
    customer_id   BIGINT      NOT NULL,
    status        VARCHAR(20) NOT NULL,
    eta           DATE        NOT NULL,
    created_at    TIMESTAMPTZ NOT NULL,
    updated_at    TIMESTAMPTZ NOT NULL,
    dispatched_at TIMESTAMPTZ,
    delivered_at  TIMESTAMPTZ,

    -- one shipment per order: a repeated OrderPaid cannot create a second one
    CONSTRAINT uq_shipments_order_id UNIQUE (order_id),
    CONSTRAINT chk_shipments_status
        CHECK (status IN ('CREATED', 'DISPATCHED', 'DELIVERED', 'CANCELLED'))
);

-- the progress job looks for shipments that have been in a status long enough
CREATE INDEX idx_shipments_status_updated_at ON shipments (status, updated_at);

CREATE TABLE shipment_status_history
(
    id          BIGSERIAL PRIMARY KEY,
    shipment_id BIGINT      NOT NULL REFERENCES shipments (id),
    from_status VARCHAR(20),
    to_status   VARCHAR(20) NOT NULL,
    changed_at  TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_shipment_status_history_shipment_id ON shipment_status_history (shipment_id);

CREATE TABLE delivery_outbox_events
(
    id            BIGSERIAL PRIMARY KEY,
    event_id      UUID        NOT NULL,
    event_type    VARCHAR(50) NOT NULL,
    order_id      BIGINT      NOT NULL,
    payload       TEXT        NOT NULL,
    status        VARCHAR(20) NOT NULL,
    attempt_count INTEGER     NOT NULL DEFAULT 0,
    locked_until  TIMESTAMPTZ,
    published_at  TIMESTAMPTZ,

    CONSTRAINT uq_delivery_outbox_events_event_id UNIQUE (event_id),
    CONSTRAINT chk_delivery_outbox_events_status CHECK (status IN ('NEW', 'SENT'))
);

CREATE INDEX idx_delivery_outbox_events_new ON delivery_outbox_events (id) WHERE status = 'NEW';

CREATE TABLE processed_events
(
    event_id     UUID PRIMARY KEY,
    event_type   VARCHAR(50) NOT NULL,
    order_id     BIGINT      NOT NULL,
    processed_at TIMESTAMPTZ NOT NULL
);
