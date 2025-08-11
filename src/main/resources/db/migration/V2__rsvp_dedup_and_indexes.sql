alter table rsvp_event
  add constraint uq_rsvp_dedupe unique (meeting_uid, attendee_email, sequence);

create index idx_participant_meeting on participant(meeting_id);
create index idx_rsvp_event_uid     on rsvp_event(meeting_uid);
