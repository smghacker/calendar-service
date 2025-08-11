package com.acme.invites.web;

import com.acme.invites.queue.RsvpMessage;
import com.acme.invites.service.RsvpProcessingService;
import java.nio.charset.StandardCharsets;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.AmqpTemplate;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Webhook endpoint that accepts RSVP (iCalendar METHOD:REPLY) messages.
 * Supports provider-agnostic formats: raw ICS text, MIME body, or JSON-wrapped.
 * Secure if configured with HMAC SHA-256 (X-Signature).
 */
@RestController
@RequestMapping("/rsvp")
public class RsvpWebhookController {

  private static final Logger log = LoggerFactory.getLogger(RsvpWebhookController.class);

  private final RsvpProcessingService processor;
  private final AmqpTemplate amqpTemplate;

  public RsvpWebhookController(RsvpProcessingService processor, AmqpTemplate amqpTemplate) {
    this.processor = processor;
      this.amqpTemplate = amqpTemplate;
  }

  /**
   * Main webhook handler for RSVP (METHOD:REPLY) ICS payloads.
   *
   * Accepts any POST body (raw byte stream). If a webhook secret is configured,
   * validates an HMAC-SHA256 header with: X-Signature: sha256=HEX
   */
  @PostMapping("/webhook")
  public ResponseEntity<Void> webhook(
          @RequestHeader(value = "X-Signature", required = false) String signature,
          @RequestBody byte[] body) {

    if (!processor.verifySignature(signature, body)) {
      return ResponseEntity.status(401).build();
    }

    String raw = new String(body, StandardCharsets.UTF_8);
    amqpTemplate.convertAndSend("rsvp.queue", new RsvpMessage(raw));

    return ResponseEntity.accepted().build();
  }

  /**
   * Lightweight healthcheck endpoint for webhook senders that test the URL.
   */
  @GetMapping("/webhook")
  public ResponseEntity<String> ping() {
    return ResponseEntity.ok("ok");
  }
}
