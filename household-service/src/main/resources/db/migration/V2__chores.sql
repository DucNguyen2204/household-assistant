-- Chore library: reusable chore templates defined per household
CREATE TABLE household.chore_templates (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    household_id UUID         NOT NULL REFERENCES household.households(id) ON DELETE CASCADE,
    title        VARCHAR(150) NOT NULL,
    description  TEXT,
    frequency    VARCHAR(20)  NOT NULL, -- DAILY | WEEKLY | MONTHLY | ONE_OFF
    points_value INT          NOT NULL DEFAULT 0,
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

-- Individual assignments of a chore to a household member or child
CREATE TABLE household.chore_assignments (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    household_id  UUID        NOT NULL REFERENCES household.households(id) ON DELETE CASCADE,
    template_id   UUID        REFERENCES household.chore_templates(id) ON DELETE SET NULL,
    title         VARCHAR(150) NOT NULL, -- snapshot at assignment time
    assignee_type VARCHAR(10) NOT NULL,  -- MEMBER | CHILD
    assignee_id   UUID        NOT NULL,
    due_date      DATE        NOT NULL,
    points_value  INT         NOT NULL DEFAULT 0,
    completed_at  TIMESTAMPTZ,
    completed_by_user_id UUID,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_chore_templates_household ON household.chore_templates(household_id);
CREATE INDEX idx_chore_assignments_household ON household.chore_assignments(household_id);
CREATE INDEX idx_chore_assignments_assignee ON household.chore_assignments(assignee_id);
CREATE INDEX idx_chore_assignments_due ON household.chore_assignments(due_date) WHERE completed_at IS NULL;
