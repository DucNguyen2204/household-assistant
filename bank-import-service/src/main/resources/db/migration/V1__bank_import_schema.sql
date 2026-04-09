CREATE EXTENSION IF NOT EXISTS "pgcrypto";

CREATE TABLE email_configs (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id         UUID NOT NULL,
    bank_name       VARCHAR(50) NOT NULL,
    email_address   VARCHAR(255) NOT NULL,
    app_password    TEXT NOT NULL,
    subject_pattern VARCHAR(255) NOT NULL,
    imap_host       VARCHAR(100) NOT NULL DEFAULT 'imap.gmail.com',
    imap_port       INT NOT NULL DEFAULT 993,
    enabled         BOOLEAN NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_email_configs_user ON email_configs(user_id);

CREATE TABLE statement_imports (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id           UUID NOT NULL,
    email_config_id   UUID REFERENCES email_configs(id) ON DELETE SET NULL,
    account_number    VARCHAR(30),
    period_start      DATE,
    period_end        DATE,
    imported_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    status            VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    transaction_count INT NOT NULL DEFAULT 0,
    imported_count    INT NOT NULL DEFAULT 0,
    merged_count      INT NOT NULL DEFAULT 0,
    error_message     TEXT
);

CREATE INDEX idx_statement_imports_user ON statement_imports(user_id, imported_at DESC);

CREATE TABLE import_failure_logs (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    statement_import_id UUID REFERENCES statement_imports(id) ON DELETE CASCADE,
    import_reference VARCHAR(60),
    amount           VARCHAR(30),
    transaction_date DATE,
    description      TEXT,
    reason           TEXT NOT NULL,
    failed_at        TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
