CREATE TABLE payment_status_history (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    payment_id    BIGINT      NOT NULL,
    from_status   VARCHAR(32),
    to_status     VARCHAR(32) NOT NULL,
    change_at     TIMESTAMP WITH TIME ZONE NOT NULL,
    change_reason VARCHAR(64) NOT NULL,

    CONSTRAINT fk_psh_payment FOREIGN KEY (payment_id) REFERENCES payments (id)
);

CREATE INDEX idx_psh_payment_id ON payment_status_history (payment_id);
