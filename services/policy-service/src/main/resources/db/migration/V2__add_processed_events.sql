-- Idempotency guard: prevents duplicate processing of the same Kafka event
CREATE TABLE IF NOT EXISTS processed_events (
    event_id     VARCHAR(255) PRIMARY KEY,
    topic        VARCHAR(255) NOT NULL,
    processed_at TIMESTAMP    NOT NULL DEFAULT now()
);
