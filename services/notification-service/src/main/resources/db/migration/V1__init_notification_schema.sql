CREATE TABLE notification_log (
    id                UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    event_id          VARCHAR(255) NOT NULL UNIQUE,
    recipient_email   VARCHAR(255) NOT NULL,
    notification_type VARCHAR(100) NOT NULL,
    status            VARCHAR(50)  NOT NULL DEFAULT 'SENT',
    error_message     TEXT,
    created_at        TIMESTAMP    NOT NULL DEFAULT now()
);

CREATE TABLE processed_events (
    event_id     VARCHAR(255) PRIMARY KEY,
    topic        VARCHAR(255) NOT NULL,
    processed_at TIMESTAMP    NOT NULL DEFAULT now()
);

CREATE INDEX idx_notification_log_recipient ON notification_log (recipient_email);
CREATE INDEX idx_notification_log_type      ON notification_log (notification_type);
