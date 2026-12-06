CREATE TABLE payments (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    order_id        BIGINT         NOT NULL,
    amount          NUMERIC(19, 4) NOT NULL,
    currency_type   VARCHAR(10)    NOT NULL,
    status          VARCHAR(32)    NOT NULL,
    idempotency_key VARCHAR(255)   NOT NULL UNIQUE
);

CREATE INDEX idx_payments_order_id  ON payments (order_id);
CREATE INDEX idx_payments_status    ON payments (status);
