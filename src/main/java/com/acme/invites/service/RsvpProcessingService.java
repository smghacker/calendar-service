
package com.acme.invites.service;

import com.acme.invites.domain.Meeting;
import com.acme.invites.domain.Participant;
import com.acme.invites.domain.RSVPStatus;
import com.acme.invites.domain.RsvpEvent;
import com.acme.invites.repository.MeetingRepository;
import com.acme.invites.repository.ParticipantRepository;
import com.acme.invites.repository.RsvpEventRepository;
import net.fortuna.ical4j.data.CalendarBuilder;
import net.fortuna.ical4j.model.Calendar;
import net.fortuna.ical4j.model.Component;
import net.fortuna.ical4j.model.Property;
import net.fortuna.ical4j.model.component.VEvent;
import net.fortuna.ical4j.model.property.Attendee;
import net.fortuna.ical4j.model.property.Method;
import net.fortuna.ical4j.model.property.Sequence;
import net.fortuna.ical4j.model.property.Uid;
import net.fortuna.ical4j.util.MapTimeZoneCache;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.TimeZone;
import java.util.UUID;

@Service
public class RsvpProcessingService {
  private static final Logger log = LoggerFactory.getLogger(RsvpProcessingService.class);

  private final RsvpEventRepository rsvpRepo;
  private final ParticipantRepository participantRepo;
  private final MeetingRepository meetingRepo;

  public RsvpProcessingService(
          RsvpEventRepository rsvpRepo,
          ParticipantRepository participantRepo,
          MeetingRepository meetingRepo) {
    this.rsvpRepo = rsvpRepo;
    this.participantRepo = participantRepo;
    this.meetingRepo = meetingRepo;
    System.setProperty("net.fortuna.ical4j.timezone.cache.impl", MapTimeZoneCache.class.getName());
    TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
  }

  @Async
  public void processAsync(byte[] raw) {
    try (ByteArrayInputStream in = new ByteArrayInputStream(raw)) {
      CalendarBuilder builder = new CalendarBuilder();
      Calendar calendar = builder.build(in);

      if (!Method.REPLY.equals(calendar.getMethod())) {
        log.info("Ignoring non-REPLY payload");
        return;
      }

      VEvent event = calendar.getComponent(Component.VEVENT);
      if (event == null) {
        log.warn("No VEVENT found in REPLY");
        return;
      }

      Uid uid = event.getUid();
      Sequence sequence = event.getSequence();
      Property partstatProp = event.getProperty("ATTENDEE");
      Attendee attendee = partstatProp instanceof Attendee ? (Attendee) partstatProp : null;

      RSVPStatus status = null;
      if (attendee != null && attendee.getParameter("PARTSTAT") != null) {
        status = RSVPStatus.valueOf(attendee.getParameter("PARTSTAT").getValue());
      }

      if (uid == null || attendee == null || status == null) {
        log.warn("Incomplete RSVP: uid={}, attendee={}, status={}", uid, attendee, status);
        return;
      }

      Instant receivedAt = event.getDateStamp() != null
              ? event.getDateStamp().getDate().toInstant()
              : Instant.now();

      upsertRsvp(uid.getValue(), attendee.getCalAddress().getSchemeSpecificPart(), sequence != null ? sequence.getSequenceNo() : 0, status, new String(raw, StandardCharsets.UTF_8));
      applyToParticipant(UUID.fromString(uid.getValue()), attendee.getCalAddress().getSchemeSpecificPart(), status, sequence != null ? sequence.getSequenceNo() : 0, receivedAt);

    } catch (Exception e) {
      log.error("Failed processing RSVP", e);
    }
  }

  @Transactional
  protected void applyToParticipant(UUID meetingUid, String attendeeEmail, RSVPStatus status, int seq, Instant receivedAt) {
    Meeting meeting = meetingRepo.findByUid(meetingUid).orElse(null);
    if (meeting == null) {
      log.warn("Meeting not found for UID {}", meetingUid);
      return;
    }

    Participant p = participantRepo.findByMeetingIdAndEmail(meeting.getId(), attendeeEmail).orElse(null);
    if (p == null) {
      log.warn("Participant not found for meeting {} and attendee {}", meeting.getId(), attendeeEmail);
      return;
    }

    if (p.getLastUpdateAt() != null && !receivedAt.isAfter(p.getLastUpdateAt())) {
      log.info("Skipping stale RSVP for {}: receivedAt={}, lastUpdateAt={}", attendeeEmail, receivedAt, p.getLastUpdateAt());
      return;
    }

    p.setStatus(status);
    p.setLastUpdateAt(receivedAt);
    p.setSequenceNum(seq);
    participantRepo.save(p);
  }

  @Transactional
  protected void upsertRsvp(String meetingUid, String attendee, int seq, RSVPStatus status, String rawText) {
    RsvpEvent ev = RsvpEvent.builder()
            .meetingUid(meetingUid)
            .attendeeEmail(attendee)
            .sequence(seq)
            .status(status)
            .rawPayload(rawText)
            .build();
    try {
      rsvpRepo.save(ev);
    } catch (Exception e) {
      log.debug("RSVP duplicate ignored: uid={}, attendee={}, seq={}", meetingUid, attendee, seq);
    }
  }
}
