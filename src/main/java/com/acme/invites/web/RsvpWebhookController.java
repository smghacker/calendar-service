package com.acme.invites.web;

import com.acme.invites.service.RsvpProcessingService;
import java.nio.charset.StandardCharsets;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/rsvp")
public class RsvpWebhookController {
  private final RsvpProcessingService processor;

  public RsvpWebhookController(RsvpProcessingService processor) {
    this.processor = processor;
  }

  /**
   * Provider-agnostic webhook: accepts either JSON with fields or raw MIME as text.
   * HMAC signature header example: X-Signature: sha256=HEX_DIGEST
   */
  @PostMapping("/webhook")
  public ResponseEntity<Void> webhook(
          @RequestHeader(value = "X-Signature", required = false) String signature,
          @RequestBody byte[] body) {

    // Verify signature; if configured but invalid → 401 so provider retries.
    if (!processor.verifySignature(signature, body)) {
      return ResponseEntity.status(401).build();
    }

    // Enqueue/process async; reply 202 so provider does not retry.
    processor.processAsync(body);
    return ResponseEntity.accepted().build();
  }

  // Simple health ping for providers that probe the endpoint.
  @GetMapping("/webhook")
  public ResponseEntity<String> ping() {
    return ResponseEntity.ok("ok");
  }
}
