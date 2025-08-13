package com.acme.invites.service;

import com.acme.invites.domain.Meeting;
import com.acme.invites.domain.RSVPStatus;
import com.acme.invites.queue.EmailMessageDispatcher;
import com.acme.invites.repository.MeetingRepository;
import com.acme.invites.web.dto.CreateMeetingRequest;
import org.junit.jupiter.api.Test;

import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class MeetingServiceTest {

    @Test
    void createsMeeting_andBatchesRecipientsIn500s() {
        MeetingRepository meetingRepo = mock(MeetingRepository.class);
        when(meetingRepo.save(any(Meeting.class))).thenAnswer(inv -> inv.getArgument(0));
        EmailMessageDispatcher dispatcher = mock(EmailMessageDispatcher.class);

        MeetingService svc = new MeetingService(meetingRepo, dispatcher);

        List<String> emails = new ArrayList<>();
        for (int i = 0; i < 1_050; i++) {
            emails.add("user" + i + "@example.com");
        }

        CreateMeetingRequest req =
                new CreateMeetingRequest(
                        "Subject",
                        "Desc",
                        ZonedDateTime.now().plusDays(1),
                        ZonedDateTime.now().plusDays(1).plusHours(1),
                        "organizer@example.com",
                        emails);

        Meeting created = svc.createMeeting(req);

        assertThat(created.getUid()).isNotNull();
        assertThat(created.getParticipants()).hasSize(1_050);
        assertThat(created.getParticipants().stream().allMatch(p -> p.getStatus() == RSVPStatus.PENDING))
                .isTrue();

        // 1050 => three batches: 500, 500, 50
        verify(dispatcher, times(3)).sendBatch(any());
        verify(meetingRepo).save(any(Meeting.class));
        verifyNoMoreInteractions(dispatcher);
    }
}
