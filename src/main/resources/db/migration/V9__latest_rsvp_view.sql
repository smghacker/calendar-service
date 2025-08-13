CREATE OR REPLACE VIEW latest_rsvps AS
SELECT DISTINCT ON (meeting_uid, attendee_email) *
FROM rsvp_event
ORDER BY meeting_uid, attendee_email, received_at DESC;

CREATE INDEX IF NOT EXISTS idx_rsvp_meeting_email
ON rsvp_event(meeting_uid, attendee_email);
