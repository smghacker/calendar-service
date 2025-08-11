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
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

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

  /** Stored as Postgres JSONB. */
  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "raw_payload", columnDefinition = "jsonb")
  private Object rawPayload;

  @Column(name = "received_at", nullable = false)
  @Builder.Default
  private Instant receivedAt = Instant.now();
}
