-- Phones that receive a client's push reminders through Expo's push service (FR-019).
CREATE TABLE IF NOT EXISTS notifications.push_devices (
    id UUID PRIMARY KEY,
    holder_id VARCHAR(64) NOT NULL,
    token VARCHAR(200) NOT NULL UNIQUE,
    registered_at TIMESTAMP NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_push_devices_holder ON notifications.push_devices (holder_id);
