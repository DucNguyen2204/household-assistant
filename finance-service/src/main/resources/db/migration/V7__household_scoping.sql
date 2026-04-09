-- Phase 1-3: Add household_id to all finance entities.
-- user_id is kept for attribution (who created/paid); household_id is the access-control dimension.
-- No FK constraints — households table lives in the household schema (household-service).

ALTER TABLE accounts     ADD COLUMN IF NOT EXISTS household_id UUID;
ALTER TABLE transactions ADD COLUMN IF NOT EXISTS household_id UUID;
ALTER TABLE budgets      ADD COLUMN IF NOT EXISTS household_id UUID;
ALTER TABLE goals        ADD COLUMN IF NOT EXISTS household_id UUID;

-- Backfill from users table (users already have household_id from V6)
UPDATE accounts     SET household_id = u.household_id FROM users u WHERE accounts.user_id = u.id;
UPDATE transactions SET household_id = u.household_id FROM users u WHERE transactions.user_id = u.id;
UPDATE budgets      SET household_id = u.household_id FROM users u WHERE budgets.user_id = u.id;
UPDATE goals        SET household_id = u.household_id FROM users u WHERE goals.user_id = u.id;

-- Indexes for household-scoped list queries
CREATE INDEX IF NOT EXISTS idx_accounts_household     ON accounts(household_id);
CREATE INDEX IF NOT EXISTS idx_transactions_household ON transactions(household_id, transaction_date DESC);
CREATE INDEX IF NOT EXISTS idx_budgets_household      ON budgets(household_id);
CREATE INDEX IF NOT EXISTS idx_goals_household        ON goals(household_id);

-- Replace per-user budget uniqueness with per-household uniqueness.
-- One budget per category per household (both parents share the same budget).
ALTER TABLE budgets DROP CONSTRAINT IF EXISTS budgets_user_id_category_id_key;
ALTER TABLE budgets ADD CONSTRAINT budgets_household_id_category_id_key UNIQUE (household_id, category_id);
