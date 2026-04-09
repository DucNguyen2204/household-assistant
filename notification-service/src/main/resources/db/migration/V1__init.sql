CREATE SCHEMA IF NOT EXISTS notification;

CREATE TABLE notification.notifications (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    household_id     UUID         NOT NULL,
    recipient_user_id UUID        NOT NULL,
    type             VARCHAR(50)  NOT NULL,
    title            VARCHAR(200) NOT NULL,
    body             TEXT         NOT NULL,
    data_json        TEXT,
    read_at          TIMESTAMPTZ,
    created_at       TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE TABLE notification.push_subscriptions (
    id         UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id    UUID  NOT NULL,
    endpoint   TEXT  NOT NULL UNIQUE,
    p256dh     TEXT  NOT NULL,
    auth       TEXT  NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_notifications_recipient  ON notification.notifications(recipient_user_id);
CREATE INDEX idx_notifications_household  ON notification.notifications(household_id);
CREATE INDEX idx_notifications_unread     ON notification.notifications(recipient_user_id) WHERE read_at IS NULL;
CREATE INDEX idx_push_subscriptions_user  ON notification.push_subscriptions(user_id);
