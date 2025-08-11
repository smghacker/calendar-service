package com.acme.invites.domain;

/**
 * Enumeration of the possible participation statuses for meeting attendees. These
 * values correspond directly to the iCalendar PARTSTAT property defined in
 * RFC 5545 and will be mapped to database enum fields via JPA.
 */
public enum RSVPStatus {
  /** The attendee has not responded to the invitation. */
  PENDING,
  /** The attendee has accepted the meeting invitation. */
  ACCEPTED,
  /** The attendee has declined the meeting invitation. */
  DECLINED,
  /** The attendee has tentatively accepted the meeting invitation. */
  TENTATIVE;
}