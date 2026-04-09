CREATE TABLE tpbank_api_configs (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    household_id    UUID NOT NULL,
    user_id         UUID NOT NULL,
    account_no      VARCHAR(30) NOT NULL,
    username        TEXT NOT NULL,
    password        TEXT NOT NULL,
    device_id       VARCHAR(255) NOT NULL,
    enabled         BOOLEAN NOT NULL DEFAULT TRUE,
    last_synced_at  TIMESTAMPTZ,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_tpbank_configs_household ON tpbank_api_configs(household_id);
CREATE INDEX idx_tpbank_configs_user ON tpbank_api_configs(user_id);

ALTER TABLE statement_imports
    ADD COLUMN tpbank_config_id UUID REFERENCES tpbank_api_configs(id) ON DELETE SET NULL,
    ADD COLUMN import_source    VARCHAR(20) NOT NULL DEFAULT 'EMAIL_PDF';
