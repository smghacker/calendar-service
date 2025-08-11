package com.acme.invites.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * RsvpEvent captures a single RSVP response received from a webhook or
 * inbox. It provides a deduplication key (meetingUid, attendeeEmail,
 * sequence) and stores the parsed status along with the raw payload.
 */
@Entity
@Table(name = "rsvp_events")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RsvpEvent {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  /** The UID of the meeting to which this RSVP applies. */
  @Column(name = "meeting_uid", nullable = false)
  private String meetingUid;

  /** The email address of the attendee sending the reply. */
  @Column(name = "attendee_email", nullable = false)
  private String attendeeEmail;

  /** Sequence number from the incoming iCalendar reply. */
  @Column(name = "sequence_num", nullable = false)
  private int sequence;

  /** Parsed status from the reply (e.g., ACCEPTED, DECLINED). */
  @Enumerated(EnumType.STRING)
  @Column(name = "status", nullable = false)
  private RSVPStatus status;

  /** Raw JSON or MIME payload for audit/debugging purposes. */
  @Column(name = "payload", columnDefinition = "TEXT")
  private String payload;

  /** Timestamp when the event was received. */
  @Column(name = "received_at", nullable = false)
  private Instant receivedAt;
}