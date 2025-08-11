package com.acme.invites.service;

import com.acme.invites.repository.RsvpEventRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

/**
 * Service responsible for processing RSVP webhook payloads. In this initial
 * iteration the service simply logs the payload and stores a placeholder
 * record; future iterations will parse iCalendar replies, deduplicate
 * events and update participant statuses.
 */
@Service
public class RsvpProcessingService {
  private static final Logger log = LoggerFactory.getLogger(RsvpProcessingService.class);
  private final RsvpEventRepository rsvpEventRepository;

  public RsvpProcessingService(RsvpEventRepository rsvpEventRepository) {
    this.rsvpEventRepository = rsvpEventRepository;
  }

  /**
   * Enqueue the incoming payload for asynchronous processing. The method is
   * annotated with {@link Async} so that Spring executes it on a separate
   * thread. When implementing real queuing, this method would instead
   * publish the payload to a message broker.
   *
   * @param payload raw provider payload
   * @param signature optional signature header used for validation
   */
  @Async
  public void enqueue(String payload, String signature) {
    // For now, just log the incoming data. Actual parsing and status
    // updates will be implemented in later iterations.
    log.info("Received RSVP payload: {} with signature {}", payload, signature);
    // TODO: parse and persist RSVP events, update participant status
  }
}