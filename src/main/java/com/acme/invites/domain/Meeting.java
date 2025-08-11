package com.acme.invites.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.ZonedDateTime;
import java.util.LinkedHashSet;
import java.util.Set;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * JPA entity representing a single meeting in the system. A meeting may
 * include multiple participants and is uniquely identified by both its
 * database identifier and its calendar UID (used in iCalendar invites).
 */
@Entity
@Table(name = "meetings")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Meeting {
  /** Primary database identifier (auto-generated). */
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  /**
   * Globally unique identifier for the meeting used in iCalendar events.
   * It should follow the format recommended by RFC 5545, e.g.,
   * {@code UUID@domain}.
   */
  @Column(name = "uid", nullable = false, unique = true, length = 255)
  private String uid;

  /**
   * Human‑readable subject line of the meeting. Appears as the SUMMARY
   * property in the iCalendar invite.
   */
  @Column(name = "subject", nullable = false)
  private String subject;

  /** Detailed description of the meeting. */
  @Column(name = "description")
  private String description;

  /** Start time in UTC. ZonedDateTime is stored as an instant. */
  @Column(name = "starts_at", nullable = false)
  private ZonedDateTime startsAt;

  /** End time in UTC. */
  @Column(name = "ends_at", nullable = false)
  private ZonedDateTime endsAt;

  /** The organizer's email address (must be a valid RFC 5322 address). */
  @Column(name = "organizer_email", nullable = false)
  private String organizerEmail;

  /**
   * Incrementing sequence number for resends/updates. Starts at zero for
   * initial invites and is incremented each time the event details change
   * (per RFC 5545 SEQUENCE property). This helps clients distinguish new
   * versions of the same event.
   */
  @Column(name = "sequence_num", nullable = false)
  private int sequence;

  /** Timestamp when the meeting was first created. */
  @Column(name = "created_at", nullable = false)
  private Instant createdAt;

  /**
   * Collection of participants associated with this meeting. A meeting owns
   * its participant records (cascade on delete). We use a LinkedHashSet
   * to preserve insertion order when iterating over participants.
   */
  @OneToMany(mappedBy = "meeting", cascade = jakarta.persistence.CascadeType.ALL, orphanRemoval = true)
  @Setter(AccessLevel.NONE)
  private Set<Participant> participants = new LinkedHashSet<>();

  /**
   * Helper method to add a participant to the meeting and set the bidirectional
   * relationship. JPA requires that both sides of a bidirectional
   * association be kept in sync.
   *
   * @param participant the new participant to add
   */
  public void addParticipant(Participant participant) {
    participants.add(participant);
    participant.setMeeting(this);
  }
}