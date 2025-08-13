DROP VIEW IF EXISTS latest_rsvps;

CREATE OR REPLACE VIEW latest_email_statuses AS
SELECT DISTINCT ON (meeting_id, recipient_email) *
FROM email_delivery_status_events
ORDER BY meeting_id, recipient_email, event_at DESC;

CREATE INDEX IF NOT EXISTS idx_email_status_meeting_email
ON email_delivery_status_events(meeting_id, recipient_email);
