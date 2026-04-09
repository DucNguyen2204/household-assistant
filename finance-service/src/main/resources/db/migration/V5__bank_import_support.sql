-- Add source tracking to transactions
ALTER TABLE transactions
    ADD COLUMN IF NOT EXISTS source VARCHAR(20) NOT NULL DEFAULT 'MANUAL',
    ADD COLUMN IF NOT EXISTS import_reference VARCHAR(60);

-- Unique constraint for dedup on import_reference (only for non-null values)
CREATE UNIQUE INDEX IF NOT EXISTS idx_transactions_import_ref
    ON transactions(import_reference)
    WHERE import_reference IS NOT NULL;

-- Log failed rows from bank import gRPC calls
CREATE TABLE IF NOT EXISTS import_failure_logs (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id       UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    import_reference VARCHAR(60),
    bank_name     VARCHAR(50),
    amount        VARCHAR(30),
    transaction_date DATE,
    description   TEXT,
    reason        TEXT NOT NULL,
    failed_at     TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_import_failure_logs_user
    ON import_failure_logs(user_id, failed_at DESC);
