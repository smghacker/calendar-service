package com.acme.invites.service;

import com.acme.invites.domain.Meeting;
import com.acme.invites.domain.Participant;
import com.acme.invites.domain.RSVPStatus;
import com.acme.invites.ics.IcsBuilder;
import com.acme.invites.mail.EmailGateway;
import com.acme.invites.mail.EmailMessage;
import com.acme.invites.repository.MeetingRepository;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Application service responsible for managing meetings: creation, update and
 * sending invitations. It coordinates persistence via the repository layer
 * and email sending via {@link EmailGateway}.
 */
@Service
public class MeetingService {
  private final MeetingRepository meetingRepository;
  private final EmailGateway emailGateway;

  public MeetingService(MeetingRepository meetingRepository, EmailGateway emailGateway) {
    this.meetingRepository = meetingRepository;
    this.emailGateway = emailGateway;
  }

  /**
   * Creates a new meeting with the given details and immediately sends
   * invitations to the participants via email.
   *
   * @param request incoming meeting creation request
   * @return the persisted meeting entity
   */
  @Transactional
  public Meeting createMeeting(com.acme.invites.web.CreateMeetingRequest request) {
    // Build meeting entity
    Meeting meeting = Meeting.builder()
        .uid(UUID.randomUUID() + "@acme")
        .subject(request.subject())
        .description(request.description())
        .startsAtUtc(request.startsAt())
        .endsAtUtc(request.endsAt())
        .organizerEmail(request.organizerEmail())
        .sequence(0)
        .createdAt(Instant.now())
        .build();
    // Add participants
    for (String email : request.participants()) {
      Participant p = Participant.builder()
          .email(email)
          .status(RSVPStatus.PENDING)
          .lastUpdateAt(null)
          .build();
      meeting.addParticipant(p);
    }
    // Persist meeting and participants
    Meeting saved = meetingRepository.save(meeting);
    // Build iCalendar attachment once using the saved entity (with participants set)
    byte[] icsBytes = IcsBuilder.buildInvite(saved);
    // Build and send email per recipient
    List<String> toAll = saved.getParticipants().stream().map(Participant::getEmail).collect(Collectors.toList());
    EmailMessage message = new EmailMessage(
        saved.getOrganizerEmail(),
        toAll,
        saved.getSubject(),
        saved.getDescription() != null ? saved.getDescription() : "",
        icsBytes,
        "invite.ics");
    emailGateway.send(message);
    return saved;
  }
}