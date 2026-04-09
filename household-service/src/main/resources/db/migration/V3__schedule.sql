-- Calendar events for the household
CREATE TABLE household.calendar_events (
    id                     UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    household_id           UUID        NOT NULL REFERENCES household.households(id) ON DELETE CASCADE,
    created_by_user_id     UUID        NOT NULL,
    type                   VARCHAR(20) NOT NULL, -- APPOINTMENT | KIDS_ACTIVITY | FAMILY | REMINDER
    title                  VARCHAR(200) NOT NULL,
    description            TEXT,
    start_time             TIMESTAMPTZ NOT NULL,
    end_time               TIMESTAMPTZ,
    all_day                BOOLEAN     NOT NULL DEFAULT FALSE,
    location               VARCHAR(300),
    rrule                  VARCHAR(500),           -- iCal4j RRULE string, null = one-off
    attendee_member_ids    UUID[]      NOT NULL DEFAULT '{}',
    attendee_child_ids     UUID[]      NOT NULL DEFAULT '{}',
    created_at             TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_calendar_events_household ON household.calendar_events(household_id);
CREATE INDEX idx_calendar_events_start     ON household.calendar_events(start_time);
