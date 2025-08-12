package com.acme.invites.web;

import com.acme.invites.queue.RsvpMessage;
import com.acme.invites.service.RsvpProcessingService;
import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.AmqpTemplate;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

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
   * Main webhook handler for RSVP (METHOD:REPLY) ICS payloads via SendGrid Inbound Parse.
   *
   * Accepts multipart/form-data with .ics file attached.
   * Verifies HMAC signature if configured.
   */
  @PostMapping(path = "/webhook", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  public ResponseEntity<Void> webhook(
          @RequestHeader(value = "X-Signature", required = false) String signature,
          @RequestParam(value = "from", required = false) String from,
          @RequestParam(value = "subject", required = false) String subject,
          @RequestParam(value = "attachments", required = false) MultipartFile[] attachments,
          HttpServletRequest request
  ) {
    log.info("Received RSVP webhook from: {} | subject: {}", from, subject);

    if (attachments == null || attachments.length == 0) {
      log.warn("No attachments found in RSVP webhook.");
      return ResponseEntity.badRequest().build();
    }

    for (MultipartFile file : attachments) {
      String filename = file.getOriginalFilename();
      if (filename != null && filename.endsWith(".ics")) {
        try {
          byte[] raw = file.getBytes();

          if (!processor.verifySignature(signature, raw)) {
            log.warn("RSVP rejected due to invalid signature");
            return ResponseEntity.status(401).build();
          }

          amqpTemplate.convertAndSend("rsvp.queue", new RsvpMessage(new String(raw, StandardCharsets.UTF_8)));
          return ResponseEntity.accepted().build();

        } catch (IOException e) {
          log.error("Failed to read .ics attachment", e);
          return ResponseEntity.status(500).build();
        }
      }
    }

    log.warn("No .ics file found in RSVP webhook.");
    return ResponseEntity.badRequest().build();
  }

  /**
   * Lightweight healthcheck endpoint for webhook senders that test the URL.
   */
  @GetMapping("/webhook")
  public ResponseEntity<String> ping() {
    return ResponseEntity.ok("ok");
  }
}
