package com.acme.invites.service;

import com.acme.invites.domain.Meeting;
import com.acme.invites.domain.Participant;
import com.acme.invites.domain.RSVPStatus;
import com.acme.invites.domain.RsvpEvent;
import com.acme.invites.repository.MeetingRepository;
import com.acme.invites.repository.ParticipantRepository;
import com.acme.invites.repository.RsvpEventRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.mockito.Mockito.*;

class RsvpProcessingServiceTest {

    UUID meetingUid = UUID.randomUUID();
    String attendeeEmail = "bob@example.com";
    Meeting meeting;
    Participant participant;

    RsvpEventRepository rsvpRepo;
    ParticipantRepository participantRepo;
    MeetingRepository meetingRepo;
    RsvpProcessingService service;

    @BeforeEach
    void setup() {
        meeting = new Meeting();
        meeting.setId(42L);
        meeting.setUid(meetingUid);

        participant = new Participant();
        participant.setEmail(attendeeEmail);
        participant.setMeeting(meeting);
        participant.setStatus(RSVPStatus.PENDING);

        rsvpRepo = mock(RsvpEventRepository.class);
        participantRepo = mock(ParticipantRepository.class);
        meetingRepo = mock(MeetingRepository.class);
        service = new RsvpProcessingService(rsvpRepo, participantRepo, meetingRepo);
    }

    @Test
    void processesValidReply() {
        when(meetingRepo.findByUid(meetingUid)).thenReturn(Optional.of(meeting));
        when(participantRepo.findByMeetingIdAndEmail(42L, attendeeEmail)).thenReturn(Optional.of(participant));

        String ics = """
        BEGIN:VCALENDAR
        METHOD:REPLY
        BEGIN:VEVENT
        UID:%s
        DTSTAMP:20250812T100000Z
        SEQUENCE:1
        ATTENDEE;CN=Bob;PARTSTAT=ACCEPTED:mailto:%s
        END:VEVENT
        END:VCALENDAR
        """.formatted(meetingUid, attendeeEmail).replace("\n", "\r\n");

        service.processAsync(ics.getBytes());

        verify(rsvpRepo).save(any(RsvpEvent.class));
        verify(participantRepo).save(argThat(p -> p.getStatus() == RSVPStatus.ACCEPTED));
    }

    @Test
    void skipsIfNotReply() {
        String ics = """
        BEGIN:VCALENDAR
        METHOD:REQUEST
        BEGIN:VEVENT
        UID:%s
        DTSTAMP:20250812T100000Z
        SEQUENCE:1
        ATTENDEE;CN=Bob;PARTSTAT=ACCEPTED:mailto:%s
        END:VEVENT
        END:VCALENDAR
        """.formatted(meetingUid, attendeeEmail).replace("\n", "\r\n");

        service.processAsync(ics.getBytes());

        verifyNoInteractions(rsvpRepo);
        verifyNoInteractions(participantRepo);
    }

    @Test
    void skipsIfNoVevent() {
        String ics = """
        BEGIN:VCALENDAR
        METHOD:REPLY
        END:VCALENDAR
        """.replace("\n", "\r\n");

        service.processAsync(ics.getBytes());

        verifyNoInteractions(rsvpRepo);
    }

    @Test
    void skipsIfMissingUidOrAttendeeOrStatus() {
        String ics = """
        BEGIN:VCALENDAR
        METHOD:REPLY
        BEGIN:VEVENT
        DTSTAMP:20250812T100000Z
        SEQUENCE:1
        END:VEVENT
        END:VCALENDAR
        """.replace("\n", "\r\n");

        service.processAsync(ics.getBytes());

        verifyNoInteractions(rsvpRepo);
    }

    @Test
    void skipsIfMeetingNotFound() {
        when(meetingRepo.findByUid(meetingUid)).thenReturn(Optional.empty());

        String ics = """
        BEGIN:VCALENDAR
        METHOD:REPLY
        BEGIN:VEVENT
        UID:%s
        DTSTAMP:20250812T100000Z
        SEQUENCE:1
        ATTENDEE;PARTSTAT=DECLINED:mailto:%s
        END:VEVENT
        END:VCALENDAR
        """.formatted(meetingUid, attendeeEmail).replace("\n", "\r\n");

        service.processAsync(ics.getBytes());

        verify(rsvpRepo).save(any());
        verify(participantRepo, never()).save(any());
    }

    @Test
    void skipsIfParticipantNotFound() {
        when(meetingRepo.findByUid(meetingUid)).thenReturn(Optional.of(meeting));
        when(participantRepo.findByMeetingIdAndEmail(42L, attendeeEmail)).thenReturn(Optional.empty());

        String ics = """
        BEGIN:VCALENDAR
        METHOD:REPLY
        BEGIN:VEVENT
        UID:%s
        DTSTAMP:20250812T100000Z
        SEQUENCE:1
        ATTENDEE;PARTSTAT=DECLINED:mailto:%s
        END:VEVENT
        END:VCALENDAR
        """.formatted(meetingUid, attendeeEmail).replace("\n", "\r\n");

        service.processAsync(ics.getBytes());

        verify(rsvpRepo).save(any());
        verify(participantRepo, never()).save(any());
    }

    @Test
    void skipsIfOutOfOrderTimestamp() {
        participant.setLastUpdateAt(Instant.parse("2025-08-12T10:01:00Z")); // newer

        when(meetingRepo.findByUid(meetingUid)).thenReturn(Optional.of(meeting));
        when(participantRepo.findByMeetingIdAndEmail(42L, attendeeEmail)).thenReturn(Optional.of(participant));

        String ics = """
        BEGIN:VCALENDAR
        METHOD:REPLY
        BEGIN:VEVENT
        UID:%s
        DTSTAMP:20250812T100000Z
        SEQUENCE:1
        ATTENDEE;PARTSTAT=ACCEPTED:mailto:%s
        END:VEVENT
        END:VCALENDAR
        """.formatted(meetingUid, attendeeEmail).replace("\n", "\r\n");

        service.processAsync(ics.getBytes());

        verify(rsvpRepo).save(any());
        verify(participantRepo, never()).save(any());
    }

    @Test
    void acceptsInOrderAfterOutOfOrder() {
        participant.setLastUpdateAt(Instant.parse("2025-08-12T10:00:00Z"));

        when(meetingRepo.findByUid(meetingUid)).thenReturn(Optional.of(meeting));
        when(participantRepo.findByMeetingIdAndEmail(42L, attendeeEmail)).thenReturn(Optional.of(participant));

        String outOfOrder = """
        BEGIN:VCALENDAR
        METHOD:REPLY
        BEGIN:VEVENT
        UID:%s
        DTSTAMP:20250812T095900Z
        SEQUENCE:1
        ATTENDEE;PARTSTAT=DECLINED:mailto:%s
        END:VEVENT
        END:VCALENDAR
        """.formatted(meetingUid, attendeeEmail).replace("\n", "\r\n");

        String inOrder = """
        BEGIN:VCALENDAR
        METHOD:REPLY
        BEGIN:VEVENT
        UID:%s
        DTSTAMP:20250812T100100Z
        SEQUENCE:2
        ATTENDEE;PARTSTAT=ACCEPTED:mailto:%s
        END:VEVENT
        END:VCALENDAR
        """.formatted(meetingUid, attendeeEmail).replace("\n", "\r\n");

        // act
        service.processAsync(outOfOrder.getBytes()); // should be skipped
        service.processAsync(inOrder.getBytes());    // should be accepted

        verify(participantRepo, times(1)).save(argThat(p -> p.getStatus() == RSVPStatus.ACCEPTED));
    }
}
