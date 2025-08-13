package com.acme.invites.web;

import com.acme.invites.service.SendGridEventService;
import com.acme.invites.web.dto.SendGridEvent;
import lombok.AllArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/sendgrid")
@AllArgsConstructor
public class SendGridWebhookController {

    private static final Logger log = LoggerFactory.getLogger(SendGridWebhookController.class);

    private final SendGridEventService eventService;

    @PostMapping("/events")
    public ResponseEntity<Void> handleSendGridEvents(@RequestBody List<SendGridEvent> events) {
        log.info("Received {} SendGrid events", events.size());
        for (SendGridEvent event : events) {
            log.debug(event.toString());
        }
        eventService.process(events);
        return ResponseEntity.ok().build();
    }
}
