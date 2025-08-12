package com.acme.invites.service;

import com.acme.invites.domain.EmailDeliveryStatusEvent;
import com.acme.invites.repository.EmailDeliveryStatusEventRepository;
import com.acme.invites.web.dto.SendGridEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class SendGridEventService {

    private static final Logger log = LoggerFactory.getLogger(SendGridEventService.class);

    private final EmailDeliveryStatusEventRepository eventRepo;

    // Fallback regex if custom_args.meeting_id is not available
    private static final Pattern MEETING_ID_PATTERN = Pattern.compile("<([\\w-]+)@acme>");

    public SendGridEventService(EmailDeliveryStatusEventRepository eventRepo) {
        this.eventRepo = eventRepo;
    }

    public void process(List<SendGridEvent> events) {
        for (SendGridEvent e : events) {
            UUID meetingId = extractMeetingId(e);
            if (meetingId == null) {
                log.warn("Could not extract meeting ID from SendGrid event: smtp-id={}, meetingId={}", e.smtpId(), e.meetingId());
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

    private static UUID extractMeetingId(SendGridEvent event) {
        // Preferred: top-level meetingId
        if (event.meetingId() != null) {
            try {
                return UUID.fromString(event.meetingId());
            } catch (IllegalArgumentException ex) {
                log.warn("Invalid UUID in top-level meetingId: {}", event.meetingId());
            }
        }

        // Fallback: parse from smtp-id
        String smtpId = event.smtpId();
        if (smtpId != null) {
            Matcher matcher = MEETING_ID_PATTERN.matcher(smtpId);
            if (matcher.find()) {
                try {
                    return UUID.fromString(matcher.group(1));
                } catch (IllegalArgumentException ex) {
                    log.warn("Invalid UUID in smtp-id pattern match: {}", matcher.group(1));
                }
            }
        }

        return null;
    }

}
