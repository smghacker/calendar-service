package com.acme.invites.service;

import com.acme.invites.domain.Meeting;
import com.acme.invites.domain.Participant;
import com.acme.invites.domain.RSVPStatus;
import com.acme.invites.domain.RsvpEvent;
import com.acme.invites.repository.MeetingRepository;
import com.acme.invites.repository.ParticipantRepository;
import com.acme.invites.repository.RsvpEventRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Very small parser for iCalendar replies (METHOD:REPLY).
 * Looks for UID, ATTENDEE (mailto:), SEQUENCE, PARTSTAT in text parts.
 * For a production system you’d use a robust ICS/MIME parser.
 */
@Service
public class RsvpProcessingService {
  private static final Logger log = LoggerFactory.getLogger(RsvpProcessingService.class);

  private final RsvpEventRepository rsvpRepo;
  private final ParticipantRepository participantRepo;
  private final MeetingRepository meetingRepo;

  private final String secret;

  // Patterns tolerant to surrounding parameters/spacing
  private static final Pattern UID = Pattern.compile("(?m)^UID[:;](.+)$");
  private static final Pattern SEQ = Pattern.compile("(?m)^SEQUENCE[:;](\\d+)$");
  private static final Pattern PARTSTAT = Pattern.compile("(?m)^PARTSTAT[:;]?(ACCEPTED|DECLINED|TENTATIVE)$");
  private static final Pattern ATTENDEE =
          Pattern.compile("(?m)^ATTENDEE[^:]*:mailto:([^\\s\\r\\n;]+)", Pattern.CASE_INSENSITIVE);
  private static final Pattern METHOD = Pattern.compile("(?m)^METHOD[:;]REPLY$", Pattern.CASE_INSENSITIVE);

  public RsvpProcessingService(
          RsvpEventRepository rsvpRepo,
          ParticipantRepository participantRepo,
          MeetingRepository meetingRepo,
          @Value("${rsvp.webhook.secret:}") String secret) {
    this.rsvpRepo = rsvpRepo;
    this.participantRepo = participantRepo;
    this.meetingRepo = meetingRepo;
    this.secret = secret == null ? "" : secret;
  }

  public boolean verifySignature(String header, byte[] body) {
    if (secret.isEmpty()) {
      // No secret configured → accept all (dev mode).
      return true;
    }
    if (header == null || !header.startsWith("sha256=")) {
      return false;
    }
    String provided = header.substring("sha256=".length()).trim();
    try {
      var mac = MessageDigest.getInstance("SHA-256");
      mac.update(secret.getBytes(StandardCharsets.UTF_8));
      byte[] digest = mac.digest(body);
      String expected = HexFormat.of().formatHex(digest);
      return MessageDigest.isEqual(
              expected.getBytes(StandardCharsets.UTF_8),
              provided.getBytes(StandardCharsets.UTF_8));
    } catch (Exception e) {
      log.warn("Signature check error", e);
      return false;
    }
  }

  @Async
  public void processAsync(byte[] raw) {
    try {
      String text = new String(raw, StandardCharsets.UTF_8);
      if (!METHOD.matcher(text).find()) {
        log.info("Ignoring non-REPLY payload");
        return;
      }
      String uid = first(UID.matcher(text)).orElse(null);
      String attendee = first(ATTENDEE.matcher(text)).orElse(null);
      Integer seq = first(SEQ.matcher(text)).map(Integer::parseInt).orElse(0);
      RSVPStatus status = first(PARTSTAT.matcher(text))
              .map(s -> RSVPStatus.valueOf(s))
              .orElse(null);

      if (uid == null || attendee == null || status == null) {
        log.warn("Incomplete RSVP: uid={}, attendee={}, status={}", uid, attendee, status);
        return;
      }

      upsertRsvp(uid, attendee, seq, status, text);
      applyToParticipant(uid, attendee, status, seq);
    } catch (Exception e) {
      log.error("Failed processing RSVP", e);
    }
  }

  private static Optional<String> first(Matcher m) {
    return m.find() ? Optional.of(m.group(1).trim()) : Optional.empty();
  }

  @Transactional
  protected void applyToParticipant(String meetingUid, String attendeeEmail, RSVPStatus status, int seq) {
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

    // 🛡 Prevent applying stale RSVP status
    if (p.getSequenceNum() != null && seq <= p.getSequenceNum()) {
      log.info("Skipping stale RSVP for {}: received seq={}, current={}", attendeeEmail, seq, p.getSequenceNum());
      return;
    }

    p.setStatus(status);
    p.setLastUpdateAt(Instant.now());
    p.setSequenceNum(seq); // ✅ Track last-seen SEQ
    participantRepo.save(p);
  }


  @Transactional
  protected void upsertRsvp(String meetingUid, String attendee, int seq, RSVPStatus status, String rawText) {
    // rely on DB unique constraint (meeting_uid, attendee_email, sequence) to dedupe
    RsvpEvent ev = RsvpEvent.builder()
            .meetingUid(meetingUid)
            .attendeeEmail(attendee)
            .sequence(seq)
            .status(status)
            .rawPayload(rawText)  // stored as JSONB column; raw text is fine too
            .build();
    try {
      rsvpRepo.save(ev);
    } catch (Exception e) {
      // duplicate → ignore
      log.debug("RSVP duplicate ignored: uid={}, attendee={}, seq={}", meetingUid, attendee, seq);
    }
  }
}
