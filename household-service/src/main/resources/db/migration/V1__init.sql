CREATE SCHEMA IF NOT EXISTS household;

CREATE TABLE household.households (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name VARCHAR(100) NOT NULL,
    invite_code VARCHAR(8) NOT NULL UNIQUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- Members are always PARENT role for now (children are child_profiles, not login accounts).
CREATE TABLE household.household_members (
    household_id UUID NOT NULL REFERENCES household.households(id) ON DELETE CASCADE,
    user_id UUID NOT NULL,
    display_name VARCHAR(100) NOT NULL,
    avatar_url VARCHAR(500),
    joined_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (household_id, user_id)
);

-- Parent-managed child profiles — no login account.
CREATE TABLE household.child_profiles (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    household_id UUID NOT NULL REFERENCES household.households(id) ON DELETE CASCADE,
    name VARCHAR(100) NOT NULL,
    birth_date DATE,
    avatar_url VARCHAR(500),
    points_balance INT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_household_members_user ON household.household_members(user_id);
CREATE INDEX idx_child_profiles_household ON household.child_profiles(household_id);
