package com.acme.invites.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Participant represents a single attendee for a meeting invitation. Each
 * participant is linked to exactly one meeting and has a participation status
 * that is updated as RSVP messages are processed.
 */
@Entity
@Table(name = "participants")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Participant {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  /** The associated meeting for this participant. */
  @ManyToOne(optional = false)
  @JoinColumn(name = "meeting_id", nullable = false)
  private Meeting meeting;

  /** The attendee's email address. */
  @Column(name = "email", nullable = false)
  private String email;

  /**
   * Current RSVP status for the attendee. Defaults to PENDING until a reply is
   * processed.
   */
  @Enumerated(EnumType.STRING)
  @Column(name = "status", nullable = false)
  private RSVPStatus status;

  /** Timestamp of the last update to this participant's status. */
  @Column(name = "last_update_at")
  private Instant lastUpdateAt;
}