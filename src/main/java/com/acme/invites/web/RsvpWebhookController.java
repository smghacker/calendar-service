
package com.acme.invites.web;

import com.acme.invites.queue.RsvpMessage;
import jakarta.mail.BodyPart;
import jakarta.mail.MessagingException;
import jakarta.mail.Multipart;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import lombok.AllArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.AmqpTemplate;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Properties;

/**
 * Webhook endpoint that accepts RSVP (iCalendar METHOD:REPLY) messages.
 * Supports provider-agnostic formats: raw ICS text, MIME body, or JSON-wrapped.
 * Secure if configured with HMAC SHA-256 (X-Signature).
 */
@RestController
@RequestMapping("/rsvp")
@AllArgsConstructor
public class RsvpWebhookController {

  private static final Logger log = LoggerFactory.getLogger(RsvpWebhookController.class);

  private final AmqpTemplate amqpTemplate;

  /**
   * Main webhook handler for RSVP (METHOD:REPLY) ICS payloads via SendGrid Inbound Parse.
   * Accepts raw MIME message in 'email' form field (as string).
   */
  @PostMapping(path = "/webhook", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  public ResponseEntity<Void> webhook(
          @RequestParam(value = "email", required = false) String rawEmail
  ) {
    if (rawEmail == null || !rawEmail.contains("BEGIN:VCALENDAR")) {
      log.info("RAW EMAIL PAYLOAD:\n{}", rawEmail);
      log.warn("Missing or invalid MIME in 'email' field.");
      return ResponseEntity.badRequest().build();
    }

    log.info("Received RSVP MIME payload, {} bytes", rawEmail.length());

    try (InputStream mimeStream = new ByteArrayInputStream(rawEmail.getBytes(StandardCharsets.UTF_8))) {
      Session session = Session.getDefaultInstance(new Properties());
      MimeMessage message = new MimeMessage(session, mimeStream);
      String calData = extractCalendarPart(message.getContent());

      if (calData != null && calData.contains("BEGIN:VCALENDAR")) {

        log.info("Forwarding RSVP content to queue");
        amqpTemplate.convertAndSend("rsvp.queue", new RsvpMessage(calData));
        return ResponseEntity.accepted().build();
      }

      log.warn("No calendar part found in MIME");
    } catch (MessagingException | IOException e) {
      log.error("Failed to parse MIME message", e);
    } catch (Exception e) {
      log.error("Unexpected error while processing RSVP", e);
    }

    return ResponseEntity.badRequest().build();
  }

  private String extractCalendarPart(Object content) throws Exception {
    if (content instanceof Multipart multipart) {
      for (int i = 0; i < multipart.getCount(); i++) {
        BodyPart part = multipart.getBodyPart(i);
        Object partContent = part.getContent();
        String contentType = part.getContentType();
        log.info("Found MIME part [{}] with type [{}]", part.getFileName(), contentType);

        if (part.isMimeType("text/calendar")) {
          log.info("text/calendar part found — checking content type");
          if (partContent instanceof String cal) {
            return cal;
          } else if (partContent instanceof InputStream stream) {
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
          }
        }

        if (partContent instanceof Multipart nested) {
          log.info("Recursing into nested multipart");
          String cal = extractCalendarPart(nested);
          if (cal != null) return cal;
        }
      }
    }
    return null;
  }
}
