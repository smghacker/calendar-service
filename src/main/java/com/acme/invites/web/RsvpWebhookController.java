package com.acme.invites.web;

import com.acme.invites.service.RsvpProcessingService;
import java.nio.charset.StandardCharsets;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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

  public RsvpWebhookController(RsvpProcessingService processor) {
    this.processor = processor;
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

    // Signature check
    if (!processor.verifySignature(signature, body)) {
      log.warn("RSVP rejected due to invalid signature");
      return ResponseEntity.status(401).build();
    }

    // Async parse & persist
    processor.processAsync(body);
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
