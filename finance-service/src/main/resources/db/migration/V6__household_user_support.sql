-- Add household_id to users so finance-service can embed it in JWT on login/refresh.
-- Nullable — null means user has not yet joined or created a household (onboarding state).
-- No FK constraint: households table lives in the household schema (owned by household-service).
ALTER TABLE users ADD COLUMN IF NOT EXISTS household_id UUID;

CREATE INDEX IF NOT EXISTS idx_users_household ON users(household_id);
