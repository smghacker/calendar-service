package com.acme.invites.domain;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Maps to table "meeting" (Flyway V1).
 */
@Entity
@Table(name = "meeting")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(exclude = "participants")
public class Meeting {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "uid", nullable = false, unique = true)
  private UUID uid;

  @Column(name = "subject", nullable = false)
  private String subject;

  @Column(name = "description")
  private String description;

  @Column(name = "starts_at_utc", nullable = false)
  private ZonedDateTime startsAtUtc;

  @Column(name = "ends_at_utc", nullable = false)
  private ZonedDateTime endsAtUtc;

  @Column(name = "organizer_email", nullable = false)
  private String organizerEmail;

  /** iTIP SEQUENCE; defaults to 0 in DB. */
  @Column(name = "sequence", nullable = false)
  @Builder.Default
  private int sequence = 0;

  @Column(name = "created_at", nullable = false)
  @Builder.Default
  private Instant createdAt = Instant.now();

  @OneToMany(mappedBy = "meeting", cascade = CascadeType.ALL, orphanRemoval = true) // on delete cascade = orphan
  @Builder.Default
  private List<Participant> participants = new ArrayList<>();

  public void addParticipant(Participant participant) {
    if (participant == null) {
      throw new IllegalArgumentException("Participant cannot be null");
    }
    participant.setMeeting(this); // set owning side
    this.participants.add(participant);
  }

}
