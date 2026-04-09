-- Idempotency key for recurring transaction generation
-- Format: {source_transaction_id}_{year}_{period} (period = month/week/dayOfYear)
ALTER TABLE transactions ADD COLUMN recurrence_key VARCHAR(150);

CREATE UNIQUE INDEX idx_transactions_recurrence_key
    ON transactions(recurrence_key)
    WHERE recurrence_key IS NOT NULL;
