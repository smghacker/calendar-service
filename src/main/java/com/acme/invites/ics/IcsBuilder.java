package com.acme.invites.ics;

import com.acme.invites.domain.Meeting;
import com.acme.invites.domain.Participant;
import java.nio.charset.StandardCharsets;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

/**
 * Utility class for constructing iCalendar (RFC 5545) invite payloads. This
 * implementation builds the calendar data as a simple UTF‑8 encoded string
 * rather than relying on an external library. It supports single meetings
 * with multiple attendees and defaults to METHOD:REQUEST.
 */
public final class IcsBuilder {

  /** Format for date‑time values (UTC) used in RFC 5545. */
  private static final DateTimeFormatter ICAL_FMT =
      DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'");

  private IcsBuilder() {
    // static utility
  }

  /**
   * Builds an iCalendar invite for the given meeting and list of attendees.
   *
   * @param meeting the meeting to represent
   * @return UTF‑8 encoded bytes of the iCalendar file content
   */
  public static byte[] buildInvite(Meeting meeting) {
    var uid = meeting.getUid();
    if (uid == null || uid.isBlank()) {
      // Generate a UID if not present; uses a domain placeholder for now
      uid = UUID.randomUUID() + "@acme";
    }
    ZonedDateTime now = ZonedDateTime.now(ZoneOffset.UTC);
    ZonedDateTime startUtc = meeting.getStartsAtUtc().withZoneSameInstant(ZoneOffset.UTC);
    ZonedDateTime endUtc = meeting.getEndsAtUtc().withZoneSameInstant(ZoneOffset.UTC);
    StringBuilder sb = new StringBuilder();
    sb.append("BEGIN:VCALENDAR\r\n");
    sb.append("PRODID:-//acme//meeting-invite-service//EN\r\n");
    sb.append("VERSION:2.0\r\n");
    sb.append("METHOD:REQUEST\r\n");
    sb.append("BEGIN:VEVENT\r\n");
    sb.append("UID:").append(uid).append("\r\n");
    sb.append("SEQUENCE:").append(meeting.getSequence()).append("\r\n");
    sb.append("DTSTAMP:").append(ICAL_FMT.format(now)).append("\r\n");
    sb.append("DTSTART:").append(ICAL_FMT.format(startUtc)).append("\r\n");
    sb.append("DTEND:").append(ICAL_FMT.format(endUtc)).append("\r\n");
    sb.append("SUMMARY:").append(escape(meeting.getSubject())).append("\r\n");
    if (meeting.getDescription() != null) {
      sb.append("DESCRIPTION:").append(escape(meeting.getDescription())).append("\r\n");
    }
    sb.append("ORGANIZER:mailto:").append(meeting.getOrganizerEmail()).append("\r\n");
    // Add each attendee as an ATTENDEE line
    if (meeting.getParticipants() != null) {
      for (Participant p : meeting.getParticipants()) {
        sb.append("ATTENDEE;CN=").append(p.getEmail())
            .append(";RSVP=TRUE:mailto:").append(p.getEmail()).append("\r\n");
      }
    }
    sb.append("END:VEVENT\r\n");
    sb.append("END:VCALENDAR\r\n");
    return sb.toString().getBytes(StandardCharsets.UTF_8);
  }

  /**
   * Escape special characters per RFC 5545. Commas, semicolons and backslashes
   * must be escaped by a backslash. Newlines must be encoded as \n.
   *
   * @param input the raw string value
   * @return escaped string safe for iCalendar
   */
  private static String escape(String input) {
    return input
        .replace("\\", "\\\\")
        .replace(",", "\\,")
        .replace(";", "\\;")
        .replace("\n", "\\n");
  }
}