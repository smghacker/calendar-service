package com.acme.invites.queue;

import com.acme.invites.service.RsvpProcessingService;
import com.rabbitmq.client.Channel;
import lombok.AllArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.context.annotation.Profile;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;

@Component
@Profile("worker")
@AllArgsConstructor
public class RsvpQueueListener {

    private static final Logger log = LoggerFactory.getLogger(RsvpQueueListener.class);

    private final RsvpProcessingService processor;

    /**
     * Main consumer for the RSVP queue with manual ack + DLQ fallback.
     */
    @RabbitListener(queues = "rsvp.queue", containerFactory = "highThroughputFactory")
    public void handle(RsvpMessage msg,
                       Channel channel,
                       @Header(AmqpHeaders.DELIVERY_TAG) long tag) {
        try {
            processor.processAsync(msg.payload().getBytes(StandardCharsets.UTF_8));
            channel.basicAck(tag, false);
        } catch (Exception e) {
            log.error("Failed to process RSVP message, sending to retry/DLQ", e);
            try {
                channel.basicNack(tag, false, false); // DLX will handle retry → DLQ
            } catch (Exception nackEx) {
                log.error("NACK failed", nackEx);
            }
        }
    }
}
