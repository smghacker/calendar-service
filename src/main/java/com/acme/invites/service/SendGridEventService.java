package com.acme.invites.service;

import com.acme.invites.domain.EmailDeliveryStatusEvent;
import com.acme.invites.repository.EmailDeliveryStatusEventRepository;
import com.acme.invites.web.dto.SendGridEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class SendGridEventService {

    private static final Logger log = LoggerFactory.getLogger(SendGridEventService.class);

    private final EmailDeliveryStatusEventRepository eventRepo;

    // Extracts <meeting-uuid>@acme from smtp-id
    private static final Pattern MEETING_ID_PATTERN = Pattern.compile("<([\\w-]+)@acme>");

    public SendGridEventService(EmailDeliveryStatusEventRepository eventRepo) {
        this.eventRepo = eventRepo;
    }

    public void process(List<SendGridEvent> events) {
        for (SendGridEvent e : events) {
            String meetingId = extractMeetingId(e.smtpId());
            if (meetingId == null) {
                log.warn("Could not extract meeting ID from smtp-id: {}", e.smtpId());
                continue;
            }

            Instant eventTime = Instant.ofEpochSecond(e.timestamp());

            EmailDeliveryStatusEvent event = EmailDeliveryStatusEvent.builder()
                    .meetingId(meetingId)
                    .recipientEmail(e.email())
                    .status(e.event())
                    .sgMessageId(e.sgMessageId())
                    .eventAt(eventTime)
                    .build();

            eventRepo.save(event);

            log.debug("Recorded event: {} for {} on meeting {}", e.event(), e.email(), meetingId);
        }
    }

    private static String extractMeetingId(String smtpId) {
        if (smtpId == null) return null;
        Matcher matcher = MEETING_ID_PATTERN.matcher(smtpId);
        return matcher.find() ? matcher.group(1) : null;
    }
}
