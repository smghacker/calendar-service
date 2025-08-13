package com.acme.invites.service;

import static org.mockito.Mockito.*;

import com.acme.invites.domain.EmailDeliveryStatusEvent;
import com.acme.invites.repository.EmailDeliveryStatusEventRepository;
import com.acme.invites.web.dto.SendGridEvent;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;

class SendGridEventServiceTest {

    @Test
    void savesValidEvents_andSkipsInvalidMeetingIds() {
        EmailDeliveryStatusEventRepository repo = mock(EmailDeliveryStatusEventRepository.class);
        SendGridEventService svc = new SendGridEventService(repo);

        UUID meetingId = UUID.randomUUID();

        SendGridEvent ok =
                new SendGridEvent(
                        "alice@example.com",
                        "delivered",
                        "SG.msg.1",
                        Instant.now().getEpochSecond(),
                        meetingId.toString());

        SendGridEvent bad =
                new SendGridEvent(
                        "opened",
                        "bob@example.com",
                        "SG.msg.2",
                        Instant.now().getEpochSecond(),
                        "NOT-A-UUID");

        svc.process(List.of(ok, bad));

        // one saved
        verify(repo, times(1)).save(any(EmailDeliveryStatusEvent.class));
        verifyNoMoreInteractions(repo);
    }
}
