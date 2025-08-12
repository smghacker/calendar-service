package com.acme.invites.domain;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

/**
 * Raw RSVP events for idempotency and audit.
 * Maps to table "rsvp_event" (Flyway V1/V2).
 */
@Entity
@Table(name = "rsvp_event")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RsvpEvent {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "meeting_uid", nullable = false)
  private String meetingUid;

  @Column(name = "attendee_email", nullable = false)
  private String attendeeEmail;

  /** iTIP SEQUENCE of the reply. */
  @Column(name = "sequence", nullable = false)
  private int sequence;

  @Enumerated(EnumType.STRING)
  @Column(name = "status", nullable = false)
  private RSVPStatus status;

  @Column(name = "raw_payload", columnDefinition = "text")
  private String rawPayload;

  @Column(name = "received_at", nullable = false)
  @Builder.Default
  private Instant receivedAt = Instant.now();
}
