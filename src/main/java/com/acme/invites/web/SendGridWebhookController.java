package com.acme.invites.web;

import com.acme.invites.web.dto.SendGridEvent;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.AmqpTemplate;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/sendgrid")
@AllArgsConstructor
@Slf4j
public class SendGridWebhookController {
    private final AmqpTemplate rabbitTemplate;

    @PostMapping("/events")
    public ResponseEntity<Void> handleSendGridEvents(@RequestBody List<SendGridEvent> events) {
        log.info("Received {} SendGrid events", events.size());
        for (SendGridEvent event : events) {
            log.debug(event.toString());
        }

        rabbitTemplate.convertAndSend("sendgrid.exchange", "sendgrid.main", events);
        return ResponseEntity.ok().build();
    }
}

