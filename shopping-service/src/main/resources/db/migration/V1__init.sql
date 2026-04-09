CREATE SCHEMA IF NOT EXISTS shopping;

CREATE TABLE shopping.shopping_lists (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    household_id UUID         NOT NULL,
    name         VARCHAR(150) NOT NULL,
    created_by   UUID         NOT NULL,
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE TABLE shopping.shopping_items (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    list_id      UUID         NOT NULL REFERENCES shopping.shopping_lists(id) ON DELETE CASCADE,
    name         VARCHAR(200) NOT NULL,
    quantity     VARCHAR(50),
    unit         VARCHAR(30),
    checked      BOOLEAN      NOT NULL DEFAULT FALSE,
    sort_order   INT          NOT NULL DEFAULT 0,
    added_by     UUID         NOT NULL,
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

-- One-off household tasks (distinct from recurring chores)
CREATE TABLE shopping.household_tasks (
    id                   UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    household_id         UUID         NOT NULL,
    title                VARCHAR(200) NOT NULL,
    description          TEXT,
    assigned_to_user_id  UUID,
    due_date             DATE,
    completed_at         TIMESTAMPTZ,
    completed_by_user_id UUID,
    created_by_user_id   UUID         NOT NULL,
    created_at           TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_shopping_lists_household ON shopping.shopping_lists(household_id);
CREATE INDEX idx_shopping_items_list      ON shopping.shopping_items(list_id);
CREATE INDEX idx_household_tasks_household ON shopping.household_tasks(household_id);
