package com.acme.invites.service;

import com.acme.invites.domain.Meeting;
import com.acme.invites.domain.Participant;
import com.acme.invites.domain.RSVPStatus;
import com.acme.invites.ics.IcsBuilder;
import com.acme.invites.mail.EmailMessageBatch;
import com.acme.invites.queue.EmailMessageDispatcher;
import com.acme.invites.repository.MeetingRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class MeetingService {

  private static final int BATCH_SIZE = 500;

  private final MeetingRepository meetingRepository;
  private final EmailMessageDispatcher emailDispatcher;

  public MeetingService(MeetingRepository meetingRepository, EmailMessageDispatcher emailDispatcher) {
    this.meetingRepository = meetingRepository;
    this.emailDispatcher = emailDispatcher;
  }

  @Transactional
  public Meeting createMeeting(com.acme.invites.web.CreateMeetingRequest request) {
    Meeting meeting = Meeting.builder()
            .uid(UUID.randomUUID())
            .subject(request.subject())
            .description(request.description())
            .startsAtUtc(request.startsAt())
            .endsAtUtc(request.endsAt())
            .organizerEmail(request.organizerEmail())
            .sequence(0)
            .createdAt(Instant.now())
            .build();

    for (String email : request.participants()) {
      Participant p = Participant.builder()
              .email(email)
              .status(RSVPStatus.PENDING)
              .lastUpdateAt(null)
              .build();
      meeting.addParticipant(p);
    }

    Meeting saved = meetingRepository.save(meeting);
    byte[] icsBytes = IcsBuilder.buildInvite(saved);

    // Batch send invitations
    List<String> allRecipients = new ArrayList<>();
    for (Participant p : saved.getParticipants()) {
      allRecipients.add(p.getEmail());
      if (allRecipients.size() == BATCH_SIZE) {
        dispatchBatch(saved, allRecipients, icsBytes);
        allRecipients.clear();
      }
    }
    if (!allRecipients.isEmpty()) {
      dispatchBatch(saved, allRecipients, icsBytes);
    }

    return saved;
  }

  private void dispatchBatch(Meeting meeting, List<String> recipients, byte[] icsBytes) {
    EmailMessageBatch batch = new EmailMessageBatch(
            meeting.getOrganizerEmail(),
            meeting.getSubject(),
            meeting.getDescription() != null ? meeting.getDescription() : "",
            recipients,
            icsBytes,
            "invite.ics",
            meeting.getUid()
    );
    emailDispatcher.sendBatch(batch); // sends to RabbitMQ
  }
}
