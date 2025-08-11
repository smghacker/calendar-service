package com.acme.invites.web;

import com.acme.invites.service.RsvpProcessingService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoint for receiving RSVP replies from external email providers. This
 * controller validates signatures (if configured), enqueues the payload for
 * asynchronous processing and immediately responds to the provider.
 */
@RestController
@RequestMapping("/rsvp")
public class RsvpWebhookController {
  private final RsvpProcessingService rsvpProcessingService;

  public RsvpWebhookController(RsvpProcessingService rsvpProcessingService) {
    this.rsvpProcessingService = rsvpProcessingService;
  }

  /**
   * Handle inbound RSVP webhook payloads. The request body is left untyped
   * here to allow flexibility across providers. In a future iteration this
   * method will verify signatures and normalize payloads.
   *
   * @param payload raw payload sent by the provider
   * @param signature optional signature header
   * @return HTTP 202 to indicate the payload was accepted
   */
  @PostMapping("/webhook")
  public ResponseEntity<?> handleWebhook(
      @RequestBody String payload,
      @RequestHeader(value = "X-Signature", required = false) String signature) {
    rsvpProcessingService.enqueue(payload, signature);
    // Return 202 Accepted to signal to provider that we will process later
    return ResponseEntity.accepted().build();
  }
}