package com.acme.invites.repository;

import com.acme.invites.domain.RsvpEvent;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * Repository for {@link RsvpEvent} persistence and deduplication lookup.
 */
@Repository
public interface RsvpEventRepository extends JpaRepository<RsvpEvent, Long> {
  /**
   * Find an existing RSVP event by its unique deduplication key. If
   * present, additional duplicates should be ignored.
   *
   * @param meetingUid UID of the meeting
   * @param attendeeEmail email of the attendee
   * @param sequence sequence number from the reply
   * @return an optional RSVP event
   */
  Optional<RsvpEvent> findByMeetingUidAndAttendeeEmailAndSequence(
      String meetingUid, String attendeeEmail, int sequence);
}