-- Email delivery status events (append-only)
CREATE TABLE email_delivery_status_events (
  id SERIAL PRIMARY KEY,
  meeting_id UUID NOT NULL,
  recipient_email TEXT NOT NULL,
  sg_message_id TEXT,
  status TEXT NOT NULL,
  event_at TIMESTAMP NOT NULL
);

-- Fast lookup for latest status per recipient
CREATE INDEX idx_email_status_latest
  ON email_delivery_status_events (meeting_id, recipient_email, event_at DESC);
