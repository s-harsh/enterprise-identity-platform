-- Audit logs table: permanent, immutable record of all domain events
CREATE TABLE audit_logs (
    id               UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    event_id         VARCHAR(255) NOT NULL UNIQUE,
    event_type       VARCHAR(100) NOT NULL,
    user_id          VARCHAR(255),
    payload          JSONB        NOT NULL,
    topic            VARCHAR(255) NOT NULL,
    kafka_offset     BIGINT,
    kafka_partition  INT,
    processed_at     TIMESTAMP    NOT NULL DEFAULT now(),
    created_at       TIMESTAMP    NOT NULL DEFAULT now()
);

-- Idempotency guard: prevents duplicate processing of the same event
CREATE TABLE processed_events (
    event_id     VARCHAR(255) PRIMARY KEY,
    topic        VARCHAR(255) NOT NULL,
    processed_at TIMESTAMP    NOT NULL DEFAULT now()
);

-- Indexes for common query patterns
CREATE INDEX idx_audit_logs_event_type ON audit_logs (event_type);
CREATE INDEX idx_audit_logs_user_id    ON audit_logs (user_id);
CREATE INDEX idx_audit_logs_created_at ON audit_logs (created_at DESC);
