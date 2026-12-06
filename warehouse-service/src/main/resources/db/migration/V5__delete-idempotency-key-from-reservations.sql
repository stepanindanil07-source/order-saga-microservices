ALTER TABLE reservations
DROP COLUMN IF EXISTS idempotency_key;