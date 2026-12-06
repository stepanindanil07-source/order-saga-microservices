-- A reservation becomes COMMITTED when its order is paid:
-- the reserved quantity is written off from stock for good.
ALTER TABLE reservations
    DROP CONSTRAINT chk_reservations_status;

ALTER TABLE reservations
    ADD CONSTRAINT chk_reservations_status
        CHECK (reservation_status IN ('ACTIVE', 'RELEASED', 'REJECTED', 'COMMITTED'));
