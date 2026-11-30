-- Day 7: notifications the consumer has already sent, so a redelivered message never sends a second email.
CREATE TABLE processed_notifications (
    id           UUID PRIMARY KEY,
    processed_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- For a future clean-up job ("delete rows older than 30 days"): redeliveries only happen within minutes.
CREATE INDEX idx_processed_notifications_processed_at ON processed_notifications (processed_at);